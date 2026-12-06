package com.example.grupodorna.ui.vehicles

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.grupodorna.R
import com.example.grupodorna.core.ui.components.DirectoryStatus
import com.example.grupodorna.core.ui.components.DornaAccessState
import com.example.grupodorna.core.ui.components.DornaEmptyState
import com.example.grupodorna.core.ui.components.DornaErrorState
import com.example.grupodorna.core.ui.components.DornaFigmaStatusBadge
import com.example.grupodorna.core.ui.components.DornaFilterChip
import com.example.grupodorna.core.ui.components.DornaFilterRow
import com.example.grupodorna.core.ui.components.DornaLoadingState
import com.example.grupodorna.core.ui.components.DornaSearchTriggerBar
import com.example.grupodorna.core.ui.theme.DornaFigmaBlue
import com.example.grupodorna.core.ui.theme.DornaFigmaBlueBg
import com.example.grupodorna.core.ui.theme.DornaFigmaGreen
import com.example.grupodorna.core.ui.theme.DornaFigmaGreenBg
import com.example.grupodorna.core.ui.theme.DornaFigmaLightBlue
import com.example.grupodorna.core.ui.theme.DornaFigmaOrange
import com.example.grupodorna.core.ui.theme.DornaFigmaOrangeBg
import com.example.grupodorna.core.ui.theme.dornaAccentBlue
import com.example.grupodorna.core.ui.theme.dornaBg
import com.example.grupodorna.core.ui.theme.dornaCardBg
import com.example.grupodorna.core.ui.theme.dornaCardBorder
import com.example.grupodorna.core.ui.theme.dornaDivider
import com.example.grupodorna.core.ui.theme.dornaIsDark
import com.example.grupodorna.core.ui.theme.dornaTextMuted
import com.example.grupodorna.core.ui.theme.dornaTextPrimary
import com.example.grupodorna.core.ui.theme.dornaTextSecondary
import com.example.grupodorna.domain.model.CompanySession
import com.example.grupodorna.domain.model.SessionState
import com.example.grupodorna.domain.model.VehicleSort
import com.example.grupodorna.domain.model.VehicleSummary
import com.example.grupodorna.domain.model.VehiclesScope
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.max

@Composable
internal fun VehiclesRoute(
    viewModel: VehiclesViewModel,
    sessionState: SessionState,
    company: CompanySession?,
    onHome: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(sessionState, company) {
        viewModel.setContext(company, sessionState == SessionState.SIGNED_IN)
        viewModel.activate()
    }
    VehiclesScreen(
        companyName = company?.company?.name,
        state = state,
        onScopeChange = viewModel::setScope,
        onQueryChange = viewModel::setQuery,
        onSearch = viewModel::search,
        onSortChange = viewModel::setSort,
        onCompanyFilterChange = viewModel::setCompanyFilter,
        onClearFilters = viewModel::clearFilters,
        onPageChange = viewModel::setPage,
        onRetry = viewModel::reload,
        onHome = onHome
    )
}

@Composable
fun VehiclesScreen(
    companyName: String?,
    state: VehiclesUiState = VehiclesUiState(),
    onScopeChange: (VehiclesScope) -> Unit = {},
    onQueryChange: (String) -> Unit = {},
    onSearch: () -> Unit = {},
    onSortChange: (VehicleSort) -> Unit = {},
    onCompanyFilterChange: (Long?) -> Unit = {},
    onClearFilters: () -> Unit = {},
    onPageChange: (Int) -> Unit = {},
    onRetry: () -> Unit = {},
    onHome: () -> Unit = {}
) {
    var showFilterCard by rememberSaveable { mutableStateOf(false) }
    val activeCompanyLabel = state.context?.company?.name ?: companyName ?: stringResource(R.string.company_not_selected)
    val controlsEnabled = state.context != null && state.status != DirectoryStatus.DENIED
    val searchEnabled = controlsEnabled && state.status in setOf(
        DirectoryStatus.LOADING,
        DirectoryStatus.DATA,
        DirectoryStatus.EMPTY,
        DirectoryStatus.ERROR
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(dornaBg())
            .testTag("vehicles_list"),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (state.status != DirectoryStatus.DENIED) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("vehicles_scope_selector"),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ScopeOptionButton(
                            label = activeCompanyLabel,
                            selected = state.scope == VehiclesScope.COMPANY,
                            onClick = { onScopeChange(VehiclesScope.COMPANY) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("vehicles_scope_company")
                        )
                        ScopeOptionButton(
                            label = stringResource(R.string.vehicles_scope_group_toggle),
                            selected = state.scope == VehiclesScope.GROUP,
                            onClick = { onScopeChange(VehiclesScope.GROUP) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("vehicles_scope_group")
                        )
                    }

                    ScopeHeadingBanner(
                        scope = state.scope,
                        activeCompanyLabel = activeCompanyLabel,
                        state = state
                    )
                }
            }

            item {
                val activeCount = (if (state.sort != VehicleSort.MATRICULA_ASC) 1 else 0) +
                    (if (state.filterCompanyId != null) 1 else 0)
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DornaSearchTriggerBar(
                        expanded = showFilterCard,
                        onToggle = { showFilterCard = !showFilterCard },
                        query = state.query,
                        activeFilterCount = activeCount,
                        enabled = searchEnabled,
                        onClear = onClearFilters,
                        toggleTag = "vehicles_search_toggle"
                    )
                    AnimatedVisibility(
                        visible = showFilterCard,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = state.query,
                                onValueChange = { if (it.length <= 100) onQueryChange(it) },
                                enabled = searchEnabled,
                                label = {
                                    Text(
                                        text = stringResource(R.string.vehicles_search_hint),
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
                                    val filterText = if (activeCount > 0) {
                                        "${stringResource(R.string.vehicles_filters_action)} ($activeCount)"
                                    } else {
                                        stringResource(R.string.vehicles_filters_action)
                                    }
                                    Text(
                                        text = filterText,
                                        color = dornaAccentBlue(),
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier
                                            .testTag("vehicles_filter_toggle")
                                            .semantics {
                                                stateDescription = if (showFilterCard) "Filtros visibles" else "Filtros ocultos"
                                            }
                                            .clickable(role = Role.Button) { showFilterCard = !showFilterCard }
                                            .padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("vehicles_search"),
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
                                keyboardActions = KeyboardActions(onSearch = { onSearch() })
                            )
                        }
                    }
                }
            }

            item {
                AnimatedVisibility(
                    visible = showFilterCard,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(dornaCardBg())
                            .border(1.dp, dornaCardBorder(), RoundedCornerShape(12.dp))
                            .padding(14.dp)
                            .testTag("vehicles_filter_card")
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = stringResource(R.string.vehicles_sort_label),
                                color = dornaTextPrimary(),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                            val availableSorts = VehicleSort.entries.filter {
                                !it.groupOnly || state.scope == VehiclesScope.GROUP
                            }
                            DornaFilterRow {
                                availableSorts.forEach { sortOption ->
                                    DornaFilterChip(
                                        label = stringResource(sortOption.labelRes()),
                                        selected = state.sort == sortOption,
                                        onClick = { onSortChange(sortOption) },
                                        enabled = controlsEnabled
                                    )
                                }
                            }

                            if (state.scope == VehiclesScope.GROUP && state.coverage != null) {
                                Text(
                                    text = stringResource(R.string.vehicles_company_filter_label),
                                    color = dornaTextMuted(),
                                    fontSize = 11.sp
                                )
                                DornaFilterRow(Modifier.testTag("vehicles_company_filters")) {
                                    DornaFilterChip(
                                        label = stringResource(R.string.vehicles_company_all),
                                        selected = state.filterCompanyId == null,
                                        onClick = { onCompanyFilterChange(null) },
                                        enabled = controlsEnabled
                                    )
                                    state.coverage.authorizedCompanies.forEach { company ->
                                        DornaFilterChip(
                                            label = company.name,
                                            selected = state.filterCompanyId == company.id,
                                            onClick = { onCompanyFilterChange(company.id) },
                                            enabled = controlsEnabled
                                        )
                                    }
                                }
                            }

                            if (state.query.isNotEmpty() || state.filterCompanyId != null || state.sort != VehicleSort.MATRICULA_ASC) {
                                TextButton(onClick = onClearFilters) {
                                    Text(stringResource(R.string.vehicles_clear_filters))
                                }
                            }
                        }
                    }
                }
            }
        }

        if (state.status in setOf(DirectoryStatus.DATA, DirectoryStatus.EMPTY)) {
            item {
                VehiclesSummaryRow(
                    state = state,
                    activeCompanyLabel = activeCompanyLabel
                )
            }
        }

        when (state.status) {
            DirectoryStatus.PENDING, DirectoryStatus.LOADING -> {
                item {
                    DornaLoadingState(
                        message = stringResource(R.string.vehicles_loading)
                    )
                }
            }
            DirectoryStatus.DENIED -> {
                item {
                    DornaAccessState()
                }
            }
            DirectoryStatus.ERROR -> {
                item {
                    DornaErrorState(
                        message = stringResource(R.string.vehicles_error),
                        onRetry = onRetry
                    )
                }
            }
            DirectoryStatus.EMPTY -> {
                item {
                    DornaEmptyState(
                        title = stringResource(R.string.vehicles_empty_title),
                        message = stringResource(R.string.vehicles_empty_message)
                    )
                }
            }
            DirectoryStatus.DATA -> {
                items(state.rows, key = { it.id }) { vehicle ->
                    VehicleCard(vehicle = vehicle)
                }
            }
        }

        if (state.status in setOf(DirectoryStatus.DATA, DirectoryStatus.EMPTY)) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = { onPageChange(state.page - 1) },
                        enabled = controlsEnabled && state.page > 0
                    ) {
                        Text(stringResource(R.string.clients_previous))
                    }
                    Text(
                        text = stringResource(
                            R.string.vehicles_page_of,
                            state.page + 1,
                            max(1L, state.totalPages)
                        ),
                        color = dornaTextSecondary(),
                        fontSize = 12.sp
                    )
                    OutlinedButton(
                        onClick = { onPageChange(state.page + 1) },
                        enabled = controlsEnabled && state.hasNext
                    ) {
                        Text(stringResource(R.string.clients_next))
                    }
                }
            }
        }

        item {
            Box(Modifier.padding(horizontal = 18.dp)) {
                TextButton(onClick = onHome) {
                    Text(stringResource(R.string.action_home))
                }
            }
        }
    }
}

@Composable
private fun ScopeOptionButton(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .height(40.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) DornaFigmaBlue else dornaCardBg())
            .border(
                1.dp,
                if (selected) DornaFigmaBlue else dornaCardBorder(),
                RoundedCornerShape(10.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (selected) Color.White else dornaTextSecondary(),
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private data class ScopeBannerVisuals(
    val title: String,
    val subtitle: String,
    val bg: Color,
    val fg: Color
)

@Composable
private fun ScopeHeadingBanner(
    scope: VehiclesScope,
    activeCompanyLabel: String,
    state: VehiclesUiState
) {
    val isDark = dornaIsDark()
    val coverage = state.coverage
    val visuals = when {
        scope == VehiclesScope.COMPANY -> ScopeBannerVisuals(
            title = activeCompanyLabel,
            subtitle = stringResource(R.string.vehicles_scope_company_desc),
            bg = if (isDark) DornaFigmaBlueBg else Color(0xFFEDF4FF),
            fg = if (isDark) DornaFigmaLightBlue else DornaFigmaBlue
        )
        coverage == null -> ScopeBannerVisuals(
            title = stringResource(R.string.vehicles_scope_group_verifying),
            subtitle = stringResource(R.string.vehicles_scope_group_verifying_desc),
            bg = dornaCardBg(),
            fg = dornaTextSecondary()
        )
        coverage.fullGroup -> ScopeBannerVisuals(
            title = stringResource(R.string.vehicles_scope_full_group_title),
            subtitle = stringResource(
                R.string.vehicles_scope_full_group_desc,
                coverage.authorizedCompanies.size
            ),
            bg = if (isDark) DornaFigmaGreenBg else Color(0xFFE5F7F0),
            fg = if (isDark) DornaFigmaGreen else Color(0xFF11845B)
        )
        else -> ScopeBannerVisuals(
            title = stringResource(R.string.vehicles_scope_authorized_title),
            subtitle = stringResource(
                R.string.vehicles_scope_authorized_desc,
                coverage.authorizedCompanies.size,
                coverage.totalGroupCompanies
            ),
            bg = if (isDark) DornaFigmaOrangeBg else Color(0xFFFFF5E5),
            fg = if (isDark) DornaFigmaOrange else Color(0xFFD97706)
        )
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(visuals.bg)
            .border(1.dp, dornaCardBorder(), RoundedCornerShape(12.dp))
            .padding(12.dp)
            .testTag("vehicles_scope_banner"),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = visuals.title,
            color = visuals.fg,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = visuals.subtitle,
            color = dornaTextSecondary(),
            fontSize = 11.sp
        )
    }
}

@Composable
private fun VehiclesSummaryRow(
    state: VehiclesUiState,
    activeCompanyLabel: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(dornaCardBg())
            .border(1.dp, dornaCardBorder(), RoundedCornerShape(12.dp))
            .padding(12.dp)
            .testTag("vehicles_summary"),
        horizontalArrangement = Arrangement.SpaceAround
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(stringResource(R.string.vehicles_total_label), color = dornaTextMuted(), fontSize = 10.sp)
            Text(
                text = "${state.totalElements}",
                color = dornaTextPrimary(),
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(stringResource(R.string.vehicles_in_page_label), color = dornaTextMuted(), fontSize = 10.sp)
            Text(
                text = "${state.rows.size}",
                color = dornaTextPrimary(),
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(stringResource(R.string.vehicles_scope_label), color = dornaTextMuted(), fontSize = 10.sp)
            val coverageText = when {
                state.scope == VehiclesScope.COMPANY -> activeCompanyLabel
                state.coverage?.fullGroup == true -> stringResource(R.string.vehicles_scope_full_short)
                state.coverage != null -> "${state.coverage.authorizedCompanies.size}/${state.coverage.totalGroupCompanies}"
                else -> "—"
            }
            Text(
                text = coverageText,
                color = dornaAccentBlue(),
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun VehicleCard(vehicle: VehicleSummary) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(dornaCardBg())
            .border(1.dp, dornaCardBorder(), RoundedCornerShape(12.dp))
            .padding(14.dp)
            .testTag("vehicle_card_${vehicle.id}")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(dornaBg()),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("V", color = dornaAccentBlue(), fontWeight = FontWeight.Bold)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = buildString {
                                append(vehicle.marca)
                                append(" ")
                                append(vehicle.modelo)
                                if (!vehicle.version.isNullOrBlank()) {
                                    append(" · ")
                                    append(vehicle.version)
                                }
                            },
                            color = dornaTextPrimary(),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${vehicle.matricula} · ${vehicle.empresaNombre}",
                            color = dornaTextSecondary(),
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(Modifier.size(8.dp))
                DornaFigmaStatusBadge(
                    status = stringResource(if (vehicle.activo) R.string.vehicles_status_active else R.string.vehicles_status_inactive)
                )
            }

            HorizontalDivider(color = dornaDivider(), thickness = 0.8.dp)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(stringResource(R.string.vehicles_km_label), color = dornaTextMuted(), fontSize = 10.sp)
                    Text(
                        text = "${formatInteger(vehicle.kilometros)} km",
                        color = dornaTextPrimary(),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Column {
                    Text(stringResource(R.string.vehicles_itv_label), color = dornaTextMuted(), fontSize = 10.sp)
                    Text(
                        text = formatIsoDate(vehicle.fechaItv) ?: stringResource(R.string.vehicles_date_unavailable),
                        color = dornaTextPrimary(),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(stringResource(R.string.vehicles_insurance_label), color = dornaTextMuted(), fontSize = 10.sp)
                    Text(
                        text = formatIsoDate(vehicle.fechaSeguro) ?: stringResource(R.string.vehicles_date_unavailable),
                        color = dornaTextPrimary(),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            val extraParts = listOfNotNull(
                vehicle.combustible?.takeIf { it.isNotBlank() },
                vehicle.color?.takeIf { it.isNotBlank() },
                vehicle.companiaSeguro?.takeIf { it.isNotBlank() }
            )
            if (extraParts.isNotEmpty()) {
                Text(
                    text = extraParts.joinToString(" · "),
                    color = dornaTextMuted(),
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

private fun VehicleSort.labelRes(): Int = when (this) {
    VehicleSort.MATRICULA_ASC -> R.string.vehicles_sort_plate
    VehicleSort.MARCA_ASC -> R.string.vehicles_sort_brand
    VehicleSort.MODELO_ASC -> R.string.vehicles_sort_model
    VehicleSort.EMPRESA_ASC -> R.string.vehicles_sort_company
    VehicleSort.ID_ASC -> R.string.vehicles_sort_id
}

private fun formatInteger(value: Int): String =
    NumberFormat.getIntegerInstance(Locale.forLanguageTag("es-ES")).format(value)

private fun formatIsoDate(value: String?): String? {
    if (value == null || !Regex("[0-9]{4}-[0-9]{2}-[0-9]{2}").matches(value)) return null
    val parts = value.split("-")
    return "${parts[2]}/${parts[1]}/${parts[0]}"
}
