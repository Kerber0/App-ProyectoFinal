package com.example.grupodorna.ui.invoices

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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.grupodorna.R
import com.example.grupodorna.core.ui.components.*
import com.example.grupodorna.core.ui.formatExactDecimal
import com.example.grupodorna.core.ui.theme.*
import com.example.grupodorna.domain.model.*

enum class InvoiceOrder(val label: Int) {
    ID_ASC(R.string.quotes_id_asc), ID_DESC(R.string.quotes_id_desc),
    NUMBER_ASC(R.string.quotes_number_asc), NUMBER_DESC(R.string.quotes_number_desc),
    DATE_ASC(R.string.quotes_date_asc), DATE_DESC(R.string.quotes_date_desc)
}

data class InvoicesState(
    val type: InvoiceType = InvoiceType.CLIENTE,
    val status: DirectoryStatus = DirectoryStatus.PENDING,
    val query: String = "",
    val order: InvoiceOrder = InvoiceOrder.ID_ASC,
    val rows: List<InvoiceSummary> = emptyList(),
    val page: Int = 0,
    val hasNext: Boolean = false,
    val stateFilter: String = "",
    val thirdFilter: String = "",
    val workFilter: String = "",
    val from: String = "",
    val until: String = "",
    val filtersPending: Boolean = false,
    val demonstration: Boolean = false,
    val isSearchPending: Boolean = false,
    val workOptions: List<Pair<Long, String>> = emptyList()
)

@Composable
fun InvoicesScreen(
    companyName: String?,
    state: InvoicesState = InvoicesState(),
    allowedTypes: Set<InvoiceType> = emptySet(),
    onType: (InvoiceType) -> Unit = {},
    onQuery: (String) -> Unit = {},
    onSearch: () -> Unit = {},
    onOrder: (InvoiceOrder) -> Unit = {},
    onPage: (Int) -> Unit = {},
    onState: (String) -> Unit = {},
    onThird: (String) -> Unit = {},
    onWork: (String) -> Unit = {},
    onFrom: (String) -> Unit = {},
    onUntil: (String) -> Unit = {},
    onApply: () -> Unit = {},
    onClear: () -> Unit = {},
    onRetry: (() -> Unit)? = null,
    onHome: () -> Unit = {},
    onOpen: ((Long) -> Unit)? = null,
    selectedId: Long? = null
) {
    val isClient = state.type == InvoiceType.CLIENTE
    val showClient = InvoiceType.CLIENTE in allowedTypes
    val showSupplier = InvoiceType.PROVEEDOR in allowedTypes

    val clientRows = remember(state.rows) { state.rows.filter { it.type == InvoiceType.CLIENTE } }
    val supplierRows = remember(state.rows) { state.rows.filter { it.type == InvoiceType.PROVEEDOR && it.workId == null } }
    val isTypeAllowed = state.type in allowedTypes
    val activeRows = if (!isTypeAllowed) emptyList() else if (isClient) clientRows else supplierRows
    val totalPending = remember(activeRows) { activeRows.sumOf { it.total } }

    val workFilterValid = state.type != InvoiceType.CLIENTE || validDocumentId(state.workFilter)
    val thirdFilterValid = validDocumentId(state.thirdFilter)
    val dateRangeValid = validDocumentRange(state.from, state.until)
    val canApply = workFilterValid && thirdFilterValid && dateRangeValid &&
            (state.type != InvoiceType.PROVEEDOR || state.workFilter.isEmpty())
    var showFilterCard by rememberSaveable { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val activeFilterCount = (if (state.order != InvoiceOrder.ID_ASC) 1 else 0) +
        (if (state.stateFilter.isNotEmpty()) 1 else 0) +
        (if (state.thirdFilter.isNotEmpty()) 1 else 0) +
        (if (state.workFilter.isNotEmpty()) 1 else 0) +
        (if (state.from.isNotEmpty() || state.until.isNotEmpty()) 1 else 0)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(dornaBg())
            .testTag("invoice_list"),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Tabs for Allowed Types
        if (showClient || showSupplier) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (showClient) {
                        val selected = state.type == InvoiceType.CLIENTE
                        val label = if (clientRows.isNotEmpty()) "Emitidas (${clientRows.size})" else "Emitidas"
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(38.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (selected) DornaFigmaBlue else dornaCardBg())
                                .border(
                                    1.dp,
                                    if (selected) DornaFigmaBlue else dornaCardBorder(),
                                    RoundedCornerShape(8.dp)
                                )
                                .clickable { onType(InvoiceType.CLIENTE) },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Emitidas",
                                color = if (selected) Color.White else dornaTextSecondary(),
                                fontSize = 12.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                    }
                    if (showSupplier) {
                        val selected = state.type == InvoiceType.PROVEEDOR
                        val label = if (supplierRows.isNotEmpty()) "Recibidas (${supplierRows.size})" else "Recibidas"
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(38.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (selected) DornaFigmaBlue else dornaCardBg())
                                .border(
                                    1.dp,
                                    if (selected) DornaFigmaBlue else dornaCardBorder(),
                                    RoundedCornerShape(8.dp)
                                )
                                .clickable { onType(InvoiceType.PROVEEDOR) },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Recibidas",
                                color = if (selected) Color.White else dornaTextSecondary(),
                                fontSize = 12.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                    }
                }
            }
        }

        // Collapsed Search/Filter Trigger Bar (opens on magnifying-glass tap)
        item {
            Box(Modifier.padding(horizontal = 18.dp)) {
                DornaSearchTriggerBar(
                    expanded = showFilterCard,
                    onToggle = { showFilterCard = !showFilterCard },
                    query = state.query,
                    activeFilterCount = activeFilterCount,
                    onClear = onClear,
                    toggleTag = "invoice_search_toggle"
                )
            }
        }

        // Expandable Search Bar + Filter Controls
        item {
            AnimatedVisibility(
                visible = showFilterCard,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = state.query,
                        onValueChange = onQuery,
                        label = {
                            Text(
                                text = stringResource(R.string.invoice_search),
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
                        trailingIcon = {
                            val filterLabel = if (activeFilterCount > 0) "Filtros ($activeFilterCount)" else "Filtros"
                            Text(
                                text = filterLabel,
                                color = dornaAccentBlue(),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier
                                    .testTag("invoice_filter_toggle")
                                    .semantics {
                                        stateDescription = if (showFilterCard) "Filtros visibles" else "Filtros ocultos"
                                    }
                                    .clickable(role = Role.Button) { showFilterCard = !showFilterCard }
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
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
                        text = "Filtros de facturas",
                        color = dornaTextPrimary(),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                    DornaFilterRow {
                        InvoiceOrder.entries.forEach { order ->
                            DornaFilterChip(
                                stringResource(order.label),
                                state.order == order,
                                { if (state.order != order) onOrder(order) }
                            )
                        }
                    }
                    if (state.type == InvoiceType.CLIENTE) {
                        OutlinedTextField(
                            value = state.workFilter,
                            onValueChange = { if (it.length <= 19) onWork(it) },
                            label = { Text("ID de la obra") },
                            placeholder = { Text("ID o seleccionar obra abajo") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                        )
                        val matchedWork = state.workOptions.find { it.first.toString() == state.workFilter }
                        if (matchedWork != null) {
                            Text(
                                text = "Obra seleccionada: ${matchedWork.second}",
                                color = DornaFigmaLightBlue,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                        if (state.workOptions.isNotEmpty()) {
                            Text(
                                text = "Seleccionar obra autorizada:",
                                color = dornaTextMuted(),
                                fontSize = 11.sp
                            )
                            DornaFilterRow {
                                state.workOptions.forEach { (wId, wName) ->
                                    val selected = state.workFilter == wId.toString()
                                    DornaFilterChip(
                                        label = wName,
                                        selected = selected,
                                        onClick = {
                                            if (selected) onWork("")
                                            else onWork(wId.toString())
                                        }
                                    )
                                }
                            }
                        }
                    }
                    Text(
                        text = "Filtrando por fecha de emisión de factura:",
                        color = dornaTextSecondary(),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                    DornaFilterRow {
                        DornaFilterChip(
                            label = "Noviembre 2026",
                            selected = state.from == "2026-11-01" && state.until == "2026-11-30",
                            onClick = {
                                onFrom("2026-11-01")
                                onUntil("2026-11-30")
                            }
                        )
                        DornaFilterChip(
                            label = "Octubre 2026",
                            selected = state.from == "2026-10-01" && state.until == "2026-10-31",
                            onClick = {
                                onFrom("2026-10-01")
                                onUntil("2026-10-31")
                            }
                        )
                        DornaFilterChip(
                            label = "Año 2026",
                            selected = state.from == "2026-01-01" && state.until == "2026-12-31",
                            onClick = {
                                onFrom("2026-01-01")
                                onUntil("2026-12-31")
                            }
                        )
                    }
                    DornaFieldPair(
                        Modifier.testTag("invoice_date_fields"),
                        first = {
                            DornaFilterField(
                                state.from, onFrom, stringResource(R.string.delivery_from),
                                enabled = true, isError = !validDocumentDate(state.from)
                            )
                        },
                        second = {
                            DornaFilterField(
                                state.until, onUntil, stringResource(R.string.delivery_until),
                                enabled = true, isError = !validDocumentRange(state.from, state.until)
                            )
                        }
                    )
                    DornaFilterRow {
                        Button(
                            onClick = onApply,
                            enabled = canApply,
                            modifier = Modifier.testTag("invoice_apply")
                        ) {
                            Text(stringResource(R.string.works_apply))
                        }
                        TextButton(onClick = onClear) {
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

        // Summary Banner (Total pendiente)
        if (state.status == DirectoryStatus.DATA) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(dornaCardBg())
                        .border(1.dp, dornaCardBorder(), RoundedCornerShape(12.dp))
                        .padding(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Total pendiente",
                                color = dornaTextSecondary(),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "${formatExactDecimal(totalPending)} €",
                                color = dornaTextPrimary(),
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = "Estas previsiones no forman parte de la liquidez.",
                            color = dornaTextMuted(),
                            fontSize = 11.sp,
                            lineHeight = 15.sp,
                            modifier = Modifier.weight(1f).padding(start = 16.dp)
                        )
                    }
                }
            }
        }

        // Status-dependent rows display
        when (state.status) {
            DirectoryStatus.DATA -> {
                if (activeRows.isNotEmpty()) {
                    items(activeRows, key = { it.id }) { row ->
                        InvoiceCardItem(
                            number = row.number,
                            title = row.thirdParty.name ?: "Factura ${row.number}",
                            amount = "${formatExactDecimal(row.total)} €",
                            dueDate = row.dueDate ?: row.date,
                            state = row.state,
                            isSelected = if (selectedId != null) selectedId == row.id else null,
                            onClick = onOpen?.let { fn -> { fn(row.id) } }
                        )
                    }
                } else {
                    item {
                        DornaEmptyState(
                            title = stringResource(R.string.invoice_empty),
                            message = stringResource(R.string.clients_empty_message)
                        )
                    }
                }
            }
            DirectoryStatus.PENDING -> {
                item {
                    DornaEmptyState(
                        title = stringResource(R.string.invoice_pending),
                        message = stringResource(R.string.clients_pending_message)
                    )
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
                        title = stringResource(R.string.invoice_empty),
                        message = stringResource(R.string.clients_empty_message)
                    )
                }
            }
        }

        // Pagination if data active
        if (state.status == DirectoryStatus.DATA && (state.page > 0 || state.hasNext)) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = { onPage(state.page - 1) }, enabled = state.page > 0) {
                        Text(stringResource(R.string.clients_previous))
                    }
                    Text(
                        text = stringResource(R.string.clients_page, state.page + 1),
                        style = MaterialTheme.typography.bodyMedium,
                        color = dornaTextPrimary()
                    )
                    TextButton(onClick = { onPage(state.page + 1) }, enabled = state.hasNext) {
                        Text(stringResource(R.string.clients_next))
                    }
                }
            }
        }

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
private fun InvoiceCardItem(
    number: String,
    title: String,
    amount: String,
    dueDate: String,
    state: String,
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
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = number,
                    color = dornaTextMuted(),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium
                )
                DornaFigmaStatusBadge(status = state)
            }

            Spacer(Modifier.height(6.dp))

            Text(
                text = title,
                color = dornaTextPrimary(),
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Vence $dueDate",
                    color = dornaTextMuted(),
                    fontSize = 11.sp
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (onClick != null) {
                        val actionLabel = stringResource(R.string.directory_open_description, number)
                        TextButton(
                            onClick = onClick,
                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp),
                            modifier = Modifier.semantics { contentDescription = actionLabel }
                        ) {
                            Text(
                                text = stringResource(R.string.client_open),
                                color = dornaAccentBlue(),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                    Text(
                        text = amount,
                        color = dornaTextPrimary(),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
