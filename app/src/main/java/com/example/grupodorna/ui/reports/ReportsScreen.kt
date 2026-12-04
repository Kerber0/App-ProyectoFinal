package com.example.grupodorna.ui.reports

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.grupodorna.R
import com.example.grupodorna.core.ui.components.*
import com.example.grupodorna.core.ui.formatExactDecimal
import com.example.grupodorna.core.ui.theme.*
import com.example.grupodorna.domain.model.*
import java.math.BigDecimal
import java.math.MathContext
import java.time.DayOfWeek
import java.time.LocalDate

data class ReportsState(
    val scope: ReportScope = ReportScope.COMPANY,
    val kind: ReportKind = ReportKind.CLIENT_BILLING,
    val from: String = "",
    val until: String = "",
    val applied: ReportSelection? = null,
    val status: DirectoryStatus = DirectoryStatus.PENDING,
    val result: ReportResult? = null,
    val groupApplied: GroupReportSelection? = null,
    val groupResult: GroupReport? = null,
    val dailyStatus: DirectoryStatus = DirectoryStatus.PENDING,
    val dailyCashFlow: DailyCashFlowReport? = null
)

@Composable
fun ReportsScreen(
    company: Company? = null,
    state: ReportsState = ReportsState(),
    allowedKinds: Set<ReportKind> = emptySet(),
    onKind: (ReportKind) -> Unit = {},
    groupAllowed: Boolean = false,
    onScope: (ReportScope) -> Unit = {},
    onFrom: (String) -> Unit = {},
    onUntil: (String) -> Unit = {},
    onApply: (ReportSelection) -> Unit = {},
    onApplyGroup: (GroupReportSelection) -> Unit = {},
    onRetry: (() -> Unit)? = null,
    onHome: () -> Unit = {},
    onDrilldown: ((ReportDrilldown) -> Unit)? = null,
    relatedSources: Set<ReportRelatedSource> = emptySet(),
    onRelated: ((ReportRelatedSource) -> Unit)? = null
) {
    var periodTab by remember { mutableStateOf(0) } // 0: Semanal, 1: Mensual
    val isMonthly = periodTab == 1
    var showFiltersPanel by rememberSaveable { mutableStateOf(false) }

    val groupTotals = state.groupResult?.totals
    val singleTotals = state.result?.totals

    val draft = company?.let { ReportSelection(it.id, state.kind, state.from, state.until) }
    val groupDraft = company?.let { GroupReportSelection(it.id, state.from, state.until) }
    val applied = state.applied?.takeIf { it.companyId == company?.id && it.kind == state.kind }
    val canApply = if (state.scope == ReportScope.GROUP) groupDraft?.isValid() == true else draft?.isValid() == true
    val allowedActive = state.kind in allowedKinds
    val appliedCoherent = allowedActive && if (state.scope == ReportScope.GROUP)
        state.groupApplied != null && state.groupApplied.requestCompanyId == company?.id
    else applied != null && applied.companyId == company?.id && applied.kind == state.kind
    val coherent = allowedActive && if (state.scope == ReportScope.GROUP)
        state.groupApplied != null && state.groupApplied.requestCompanyId == company?.id &&
            state.groupResult?.matches(state.groupApplied) == true
    else applied != null && state.result?.matches(applied) == true

    val finalBalanceText = when {
        groupTotals != null -> "${formatExactDecimal(groupTotals.registeredCashFlow)} €"
        singleTotals is ReportValues.Movements -> "${formatExactDecimal(singleTotals.amount)} €"
        singleTotals is ReportValues.Billing -> "${formatExactDecimal(singleTotals.total)} €"
        singleTotals is ReportValues.Balances -> "${formatExactDecimal(singleTotals.registered)} €"
        state.status == DirectoryStatus.LOADING -> "—"
        else -> "0,00 €"
    }

    val isPeriodEmpty = when {
        groupTotals != null -> groupTotals.collections.amount == BigDecimal.ZERO && groupTotals.payments.amount == BigDecimal.ZERO && groupTotals.clientBilling.invoices == 0L
        singleTotals is ReportValues.Billing -> singleTotals.invoices == 0L && singleTotals.total == BigDecimal.ZERO
        singleTotals is ReportValues.Movements -> singleTotals.movements == 0L && singleTotals.amount == BigDecimal.ZERO
        singleTotals is ReportValues.Balances -> singleTotals.invoices == 0L && singleTotals.registered == BigDecimal.ZERO
        state.result != null && state.result.months.isNotEmpty() && state.result.months.all { m ->
            when (val v = m.values) {
                is ReportValues.Billing -> v.invoices == 0L && v.total == BigDecimal.ZERO
                is ReportValues.Movements -> v.movements == 0L && v.amount == BigDecimal.ZERO
                is ReportValues.Balances -> v.invoices == 0L && v.registered == BigDecimal.ZERO
            }
        } -> true
        else -> false
    }

    val trendValue: String? = when {
        state.result?.months != null && state.result.months.size >= 2 -> {
            val m1 = state.result.months[state.result.months.size - 2].values
            val m2 = state.result.months[state.result.months.size - 1].values
            val v1 = when (m1) {
                is ReportValues.Billing -> m1.total
                is ReportValues.Movements -> m1.amount
                is ReportValues.Balances -> m1.registered
            }
            val v2 = when (m2) {
                is ReportValues.Billing -> m2.total
                is ReportValues.Movements -> m2.amount
                is ReportValues.Balances -> m2.registered
            }
            if (v1 > BigDecimal.ZERO) {
                val pct = ((v2 - v1).toDouble() / v1.toDouble() * 100).toInt()
                "${if (pct >= 0) "+" else ""}$pct%"
            } else if (v2 > BigDecimal.ZERO) "+100%" else "0%"
        }
        else -> null
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(dornaBg())
            .testTag("reports_screen"),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.Top
    ) {
        // Segmented Tabs + Magnifying-Glass Filter Toggle
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 18.dp, end = 18.dp, bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(Modifier.weight(1f)) {
                    DornaFigmaSegmentedControl(
                        options = listOf("Semanal", "Mensual"),
                        selectedIndex = periodTab,
                        onSelectIndex = { periodTab = it }
                    )
                }
                if (allowedKinds.isNotEmpty() && state.kind in allowedKinds) {
                    IconButton(
                        onClick = { showFiltersPanel = !showFiltersPanel },
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (showFiltersPanel) DornaFigmaBlue else dornaCardBg())
                            .border(1.dp, if (showFiltersPanel) DornaFigmaBlue else dornaCardBorder(), RoundedCornerShape(10.dp))
                            .testTag("reports_filter_toggle")
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_search),
                            contentDescription = if (showFiltersPanel) "Cerrar filtros de informes" else "Buscar y filtrar informes",
                            tint = if (showFiltersPanel) Color.White else dornaAccentBlue(),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        // Period header
        item {
            val activePeriodFrom = if (state.scope == ReportScope.GROUP) state.groupApplied?.from else applied?.from
            val activePeriodUntil = if (state.scope == ReportScope.GROUP) state.groupApplied?.until else applied?.until
            val periodHeaderText = if (state.status == DirectoryStatus.DATA && appliedCoherent && activePeriodFrom != null && activePeriodUntil != null) {
                if (isMonthly) "Evolución mensual · $activePeriodFrom — $activePeriodUntil"
                else "Flujo diario · $activePeriodFrom — $activePeriodUntil"
            } else {
                "Selecciona un rango de fechas y pulsa Aplicar"
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 18.dp, end = 18.dp, bottom = 14.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(dornaCardBg())
                    .border(1.dp, dornaCardBorder(), RoundedCornerShape(10.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Text(
                    text = periodHeaderText,
                    color = dornaTextPrimary(),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }

        // Collapsible filter panel (collapsed by default so charts appear immediately)
        if (allowedKinds.isNotEmpty() && state.kind in allowedKinds) {
            item {
                AnimatedVisibility(
                    visible = showFiltersPanel,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 18.dp, end = 18.dp, bottom = 14.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(dornaCardBg())
                            .border(1.dp, dornaCardBorder(), RoundedCornerShape(12.dp))
                            .padding(14.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Filtros de informes",
                                    color = dornaTextPrimary(),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                TextButton(
                                    onClick = { showFiltersPanel = false },
                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)
                                ) {
                                    Text("Cerrar", color = dornaAccentBlue(), fontSize = 12.sp)
                                }
                            }
                            Text(
                                text = stringResource(R.string.reports_scope_note),
                                color = dornaTextSecondary(),
                                fontSize = 11.sp
                            )
                        DornaFilterRow {
                            DornaFilterChip(
                                stringResource(R.string.reports_scope_company),
                                state.scope == ReportScope.COMPANY,
                                { onScope(ReportScope.COMPANY) }
                            )
                            if (groupAllowed) {
                                DornaFilterChip(
                                    stringResource(R.string.reports_scope_group),
                                    state.scope == ReportScope.GROUP,
                                    { onScope(ReportScope.GROUP) }
                                )
                            }
                        }
                        DornaFilterRow {
                            allowedKinds.forEach { kind ->
                                DornaFilterChip(
                                    stringResource(when (kind) {
                                        ReportKind.CLIENT_BILLING -> R.string.reports_client_billing
                                        ReportKind.SUPPLIER_BILLING -> R.string.reports_supplier_billing
                                        ReportKind.COLLECTIONS -> R.string.reports_collections
                                        ReportKind.PAYMENTS -> R.string.reports_payments
                                        ReportKind.CLIENT_BALANCES -> R.string.reports_client_balances
                                        ReportKind.SUPPLIER_BALANCES -> R.string.reports_supplier_balances
                                    }),
                                    state.kind == kind,
                                    { if (state.kind != kind) onKind(kind) }
                                )
                            }
                        }
                        DornaFilterRow {
                            DornaFilterChip(
                                label = "Semana 16–22 nov 2026",
                                selected = state.from == "2026-11-16" && state.until == "2026-11-22",
                                onClick = {
                                    onFrom("2026-11-16")
                                    onUntil("2026-11-22")
                                }
                            )
                            DornaFilterChip(
                                label = "Noviembre 2026",
                                selected = state.from == "2026-11-01" && state.until == "2026-11-30",
                                onClick = {
                                    onFrom("2026-11-01")
                                    onUntil("2026-11-30")
                                }
                            )
                            DornaFilterChip(
                                label = "Febrero 2026",
                                selected = state.from == "2026-02-01" && state.until == "2026-02-28",
                                onClick = {
                                    onFrom("2026-02-01")
                                    onUntil("2026-02-28")
                                }
                            )
                        }
                        DornaFieldPair(
                            Modifier.testTag("report_date_fields"),
                            first = {
                                DornaFilterField(
                                    state.from, onFrom, stringResource(R.string.delivery_from),
                                    enabled = true, isError = state.from.isNotEmpty() && !validDocumentDate(state.from)
                                )
                            },
                            second = {
                                DornaFilterField(
                                    state.until, onUntil, stringResource(R.string.delivery_until),
                                    enabled = true, isError = state.until.isNotEmpty() && !validReportPeriod(state.from, state.until)
                                )
                            }
                        )
                        OutlinedButton(
                            onClick = {
                                if (state.scope == ReportScope.GROUP) {
                                    groupDraft?.takeIf { it.isValid() }?.let(onApplyGroup)
                                } else {
                                    draft?.takeIf { it.isValid() }?.let(onApply)
                                }
                            },
                            enabled = canApply,
                            modifier = Modifier.testTag("reports_apply")
                        ) {
                            Text(stringResource(R.string.works_apply))
                        }
                    }
                    }
                }
            }
        }

        // Retained applied period display
        if (state.status == DirectoryStatus.DATA && state.kind in allowedKinds) {
            val periodFrom = if (state.scope == ReportScope.GROUP) state.groupApplied?.from else applied?.from
            val periodUntil = if (state.scope == ReportScope.GROUP) state.groupApplied?.until else applied?.until
            if (periodFrom != null && periodUntil != null) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 18.dp, end = 18.dp, bottom = 14.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(dornaCardBg())
                            .border(1.dp, dornaCardBorder(), RoundedCornerShape(10.dp))
                            .padding(12.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.reports_applied_period, periodFrom, periodUntil),
                            color = dornaAccentBlue(),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }

        // Status handling
        when (state.status) {
            DirectoryStatus.LOADING -> {
                item {
                    Box(Modifier.fillMaxWidth().padding(start = 18.dp, end = 18.dp, top = 10.dp, bottom = 24.dp), contentAlignment = Alignment.Center) {
                        DornaLoadingState()
                    }
                }
            }
            DirectoryStatus.ERROR -> {
                item {
                    Box(Modifier.fillMaxWidth().padding(start = 18.dp, end = 18.dp, bottom = 14.dp)) {
                        DornaErrorState(stringResource(R.string.clients_error), onRetry = onRetry)
                    }
                }
            }
            DirectoryStatus.DENIED -> {
                item {
                    Box(Modifier.fillMaxWidth().padding(start = 18.dp, end = 18.dp, bottom = 14.dp)) {
                        DornaAccessState()
                    }
                }
            }
            else -> {}
        }

        // Monthly chart & breakdown for single company report
        if (state.scope == ReportScope.COMPANY && state.status == DirectoryStatus.DATA && coherent && state.result != null) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 18.dp, end = 18.dp, bottom = 14.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(dornaCardBg())
                        .border(1.dp, dornaCardBorder(), RoundedCornerShape(12.dp))
                        .padding(14.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = stringResource(R.string.reports_totals),
                            color = dornaTextPrimary(),
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                        ReportValueFields(state.result.totals)
                    }
                }
            }
        }
        if (state.scope == ReportScope.COMPANY && state.status == DirectoryStatus.DATA && coherent && state.result != null && applied != null) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 18.dp, end = 18.dp, bottom = 14.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(dornaCardBg())
                        .border(1.dp, dornaCardBorder(), RoundedCornerShape(12.dp))
                        .padding(14.dp)
                ) {
                    if (state.result.monthlySeries(applied) != null) {
                        ReportMonthlyChart(state.result, applied, Modifier.testTag("reports_monthly_chart"))
                    } else {
                        Text(
                            text = stringResource(R.string.report_chart_balance_unavailable),
                            color = dornaTextSecondary(),
                            fontSize = 12.sp
                        )
                    }
                }
            }
            state.result.months.forEach { month ->
                item(key = "${month.month}_header") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp)
                            .clip(RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp))
                            .background(dornaCardBg())
                            .padding(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 4.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.reports_month, month.month),
                            color = dornaTextPrimary(),
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                    }
                }
                val entryCount = when (month.values) {
                    is ReportValues.Billing -> 5
                    is ReportValues.Movements -> 2
                    is ReportValues.Balances -> 4
                }
                items(entryCount, key = { idx -> "${month.month}_$idx" }) { idx ->
                    val entries = reportValueEntries(month.values)
                    val (labelText, emphasized) = entries[idx]
                    val isLast = idx == entries.lastIndex
                    val shape = if (isLast) RoundedCornerShape(bottomStart = 12.dp, bottomEnd = 12.dp) else RoundedCornerShape(0.dp)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 18.dp, end = 18.dp, bottom = if (isLast) 14.dp else 0.dp)
                            .clip(shape)
                            .background(dornaCardBg())
                            .padding(start = 14.dp, end = 14.dp, top = 2.dp, bottom = if (isLast) 12.dp else 2.dp)
                    ) {
                        Text(
                            text = labelText,
                            modifier = Modifier.fillMaxWidth(),
                            color = if (emphasized) dornaTextPrimary() else dornaTextSecondary(),
                            fontWeight = if (emphasized) FontWeight.Bold else FontWeight.Normal,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }

        // Related sources action block
        if (relatedSources.isNotEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 18.dp, end = 18.dp, bottom = 14.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(dornaCardBg())
                        .border(1.dp, dornaCardBorder(), RoundedCornerShape(12.dp))
                        .padding(14.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = stringResource(R.string.reports_related_title),
                            color = dornaTextPrimary(),
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                        if (onRelated != null) {
                            relatedSources.forEach { source ->
                                Button(
                                    onClick = { onRelated(source) },
                                    colors = ButtonDefaults.buttonColors(containerColor = DornaFigmaBlue)
                                ) {
                                    Text(
                                        text = stringResource(when (source) {
                                            ReportRelatedSource.DUES -> R.string.reports_related_dues
                                            ReportRelatedSource.WORKS -> R.string.reports_related_works
                                            ReportRelatedSource.QUOTES -> R.string.reports_related_quotes
                                        }),
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (state.status == DirectoryStatus.DATA && appliedCoherent && state.kind in allowedKinds) {
            val appliedFrom = if (state.scope == ReportScope.GROUP) state.groupApplied?.from else applied?.from
            val appliedUntil = if (state.scope == ReportScope.GROUP) state.groupApplied?.until else applied?.until
            val validDaily = state.dailyCashFlow?.takeIf { flow ->
                state.dailyStatus == DirectoryStatus.DATA &&
                    company != null &&
                    appliedFrom != null &&
                    appliedUntil != null &&
                    flow.matches(state.scope, company.id, appliedFrom, appliedUntil)
            }
            val hasEuroCashFlowSummary = validDaily != null || (groupTotals != null && coherent)
            val realCollections = when {
                groupTotals != null && coherent -> groupTotals.collections.amount
                validDaily != null -> validDaily.totals.collections
                else -> null
            }
            val realPayments = when {
                groupTotals != null && coherent -> groupTotals.payments.amount
                validDaily != null -> validDaily.totals.payments
                else -> null
            }
            val realNet = when {
                groupTotals != null && coherent -> groupTotals.registeredCashFlow
                validDaily != null -> validDaily.totals.netFlow
                else -> null
            }
            val displayCollectionsText = realCollections?.let { "+${formatExactDecimal(it)} €" } ?: "No disponible"
            val displayPaymentsText = realPayments?.let { "-${formatExactDecimal(it)} €" } ?: "No disponible"
            val displayNetText = realNet?.let {
                "${if (it >= BigDecimal.ZERO) "+" else ""}${formatExactDecimal(it)} €"
            } ?: "No disponible"

            if (hasEuroCashFlowSummary) {
            // Saldo final / flujo neto balance card (real server Euro figures only)
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 18.dp, end = 18.dp, bottom = 14.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(dornaCardBg())
                        .border(1.dp, dornaCardBorder(), RoundedCornerShape(14.dp))
                        .padding(16.dp)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Flujo neto / Total del período",
                                color = dornaTextSecondary(),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium
                            )
                            if (trendValue != null) {
                                DornaFigmaTrendBadge(trend = trendValue, positive = !trendValue.startsWith("-"))
                            } else {
                                Text(
                                    text = "Tendencia: No disponible",
                                    color = dornaTextMuted(),
                                    fontSize = 10.sp
                                )
                            }
                        }

                        Spacer(Modifier.height(8.dp))

                        Text(
                            text = if (isPeriodEmpty) "0,00 €" else finalBalanceText,
                            color = dornaTextPrimary(),
                            fontSize = 28.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.5).sp
                        )

                        Spacer(Modifier.height(6.dp))

                        Text(
                            text = "Saldo inicial: No disponible (sin serie previa)",
                            color = dornaTextMuted(),
                            fontSize = 11.sp
                        )
                    }
                }
            }

            // 3 Mini Metric Cards
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 18.dp, end = 18.dp, bottom = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val isDark = dornaIsDark()
                    val greenColor = if (isDark) DornaFigmaGreen else Color(0xFF0D7A54)
                    val redColor = if (isDark) DornaFigmaRed else Color(0xFFC81E1E)
                    ReportSummaryMiniCard(
                        title = "Cobros reales",
                        value = displayCollectionsText,
                        valueColor = if (realCollections != null) greenColor else dornaTextMuted(),
                        modifier = Modifier.weight(1f)
                    )
                    ReportSummaryMiniCard(
                        title = "Pagos reales",
                        value = displayPaymentsText,
                        valueColor = if (realPayments != null) dornaTextPrimary() else dornaTextMuted(),
                        modifier = Modifier.weight(1f)
                    )
                    ReportSummaryMiniCard(
                        title = "Flujo neto",
                        value = displayNetText,
                        valueColor = when {
                            realNet == null -> dornaTextMuted()
                            realNet < BigDecimal.ZERO -> redColor
                            else -> dornaAccentBlue()
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            }

            val showCashFlowChartCard = if (isMonthly) {
                hasEuroCashFlowSummary || (state.scope == ReportScope.GROUP && state.dailyStatus == DirectoryStatus.LOADING)
            } else {
                validDaily != null || state.dailyStatus in setOf(DirectoryStatus.LOADING, DirectoryStatus.ERROR, DirectoryStatus.DENIED)
            }

            // Real Bidirectional Bar Chart (Daily Net Flow or Monthly Aggregate)
            if (showCashFlowChartCard) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 18.dp, end = 18.dp, bottom = 14.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(dornaCardBg())
                        .border(1.dp, dornaCardBorder(), RoundedCornerShape(14.dp))
                        .padding(16.dp)
                        .testTag("reports_cashflow_card")
                ) {
                    Column {
                        Text(
                            text = if (isMonthly) "Evolución mensual" else "Flujo neto por día",
                            color = dornaTextPrimary(),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = if (isMonthly) "Agregación mensual verificada (€)"
                            else "Cobros menos pagos ejecutados por fecha efectiva (€)",
                            color = dornaTextMuted(),
                            fontSize = 11.sp
                        )

                        Spacer(Modifier.height(14.dp))

                        if (isMonthly) {
                            val monthlyPoints: List<BarChartDatum>? = when {
                                state.scope == ReportScope.COMPANY && state.result != null -> {
                                    state.result.monthlySeries(applied!!)?.points?.map { p ->
                                        BarChartDatum(
                                            id = p.label,
                                            primaryLabel = p.label.takeLast(2),
                                            secondaryLabel = p.label.take(4),
                                            detailTitle = p.label,
                                            netValue = p.value
                                        )
                                    }
                                }
                                state.scope == ReportScope.GROUP && validDaily != null -> {
                                    validDaily.days.groupBy { it.date.take(7) }.entries
                                        .sortedBy { it.key }
                                        .map { (monthKey, list) ->
                                            val monthCollections = list.fold(BigDecimal.ZERO) { acc, d -> acc.add(d.collections) }
                                            val monthPayments = list.fold(BigDecimal.ZERO) { acc, d -> acc.add(d.payments) }
                                            val monthNet = list.fold(BigDecimal.ZERO) { acc, d -> acc.add(d.netFlow) }
                                            BarChartDatum(
                                                id = monthKey,
                                                primaryLabel = monthKey.takeLast(2),
                                                secondaryLabel = monthKey.take(4),
                                                detailTitle = monthKey,
                                                netValue = monthNet,
                                                collections = monthCollections,
                                                payments = monthPayments
                                            )
                                        }
                                }
                                else -> null
                            }

                            when {
                                state.scope == ReportScope.GROUP && state.dailyStatus == DirectoryStatus.LOADING -> DornaLoadingState()
                                monthlyPoints == null -> Text(
                                    text = stringResource(R.string.report_chart_balance_unavailable),
                                    color = dornaTextSecondary(),
                                    fontSize = 12.sp
                                )
                                monthlyPoints.all { it.netValue.compareTo(BigDecimal.ZERO) == 0 } && isPeriodEmpty -> EmptyChartPlaceholder()
                                else -> RealBidirectionalBarChart(points = monthlyPoints)
                            }
                        } else {
                            when (state.dailyStatus) {
                                DirectoryStatus.LOADING, DirectoryStatus.PENDING -> DornaLoadingState()
                                DirectoryStatus.DENIED -> Text(
                                    text = "Flujo neto diario no autorizado para los permisos actuales (requiere cobros y pagos).",
                                    color = dornaTextSecondary(),
                                    fontSize = 12.sp
                                )
                                DirectoryStatus.ERROR -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(
                                        text = "No se pudo obtener la serie diaria real desde el servidor.",
                                        color = DornaFigmaRed,
                                        fontSize = 12.sp
                                    )
                                    if (onRetry != null) {
                                        OutlinedButton(onClick = onRetry) {
                                            Text(stringResource(R.string.action_retry))
                                        }
                                    }
                                }
                                DirectoryStatus.DATA, DirectoryStatus.EMPTY -> {
                                    if (validDaily == null) {
                                        Text(
                                            text = "Serie diaria no disponible para la respuesta recibida.",
                                            color = dornaTextSecondary(),
                                            fontSize = 12.sp
                                        )
                                    } else if (validDaily.days.all {
                                            it.collectionMovements == 0L &&
                                                it.paymentMovements == 0L &&
                                                it.netFlow.compareTo(BigDecimal.ZERO) == 0
                                        }
                                    ) {
                                        EmptyChartPlaceholder()
                                    } else {
                                        val dailyPoints = validDaily.days.map { day ->
                                            val parsed = LocalDate.parse(day.date)
                                            BarChartDatum(
                                                id = day.date,
                                                primaryLabel = spanishWeekdayInitial(parsed.dayOfWeek),
                                                secondaryLabel = "${parsed.dayOfMonth.toString().padStart(2, '0')}/${parsed.monthValue.toString().padStart(2, '0')}",
                                                detailTitle = day.date,
                                                netValue = day.netFlow,
                                                collections = day.collections,
                                                payments = day.payments
                                            )
                                        }
                                        RealBidirectionalBarChart(points = dailyPoints)
                                    }
                                }
                            }
                        }
                    }
                }
            }
            }

            if (hasEuroCashFlowSummary) {
            // Pagos ejecutados
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 18.dp, end = 18.dp, bottom = 14.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(dornaCardBg())
                        .border(1.dp, dornaCardBorder(), RoundedCornerShape(14.dp))
                        .padding(16.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Pagos ejecutados",
                                color = dornaTextPrimary(),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = realPayments?.let { "${formatExactDecimal(it)} €" } ?: "No disponible",
                                color = dornaTextPrimary(),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = "Desglose analítico por categoría: no disponible en el contrato actual.",
                            color = dornaTextMuted(),
                            fontSize = 11.sp
                        )
                    }
                }
            }
            }
        }

        item {
            OutlinedButton(
                onClick = onHome,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp)
            ) {
                Text(stringResource(R.string.action_home))
            }
        }
    }
}

@Composable
private fun reportValueEntries(values: ReportValues): List<Pair<String, Boolean>> = when (values) {
    is ReportValues.Billing -> listOf(
        stringResource(R.string.reports_invoice_count, values.invoices) to true,
        stringResource(R.string.reports_subtotal, formatExactDecimal(values.subtotal)) to false,
        stringResource(R.string.reports_discount, formatExactDecimal(values.discount)) to false,
        stringResource(R.string.reports_taxes, formatExactDecimal(values.taxes)) to false,
        stringResource(R.string.reports_total, formatExactDecimal(values.total)) to true
    )
    is ReportValues.Movements -> listOf(
        stringResource(R.string.reports_movement_count, values.movements) to true,
        stringResource(R.string.reports_amount, formatExactDecimal(values.amount)) to true
    )
    is ReportValues.Balances -> listOf(
        stringResource(R.string.reports_invoice_count, values.invoices) to true,
        stringResource(R.string.reports_invoiced, formatExactDecimal(values.invoiced)) to false,
        stringResource(R.string.reports_registered, formatExactDecimal(values.registered)) to false,
        stringResource(R.string.reports_arithmetic, formatExactDecimal(values.arithmetic)) to true
    )
}

@Composable
private fun ReportValueFields(values: ReportValues) {
    reportValueEntries(values).forEach { (text, emphasized) ->
        Text(
            text = text,
            modifier = Modifier.fillMaxWidth(),
            color = if (emphasized) dornaTextPrimary() else dornaTextSecondary(),
            fontWeight = if (emphasized) FontWeight.Bold else FontWeight.Normal,
            fontSize = 12.sp
        )
    }
}

private data class BarChartDatum(
    val id: String,
    val primaryLabel: String,
    val secondaryLabel: String,
    val detailTitle: String,
    val netValue: BigDecimal,
    val collections: BigDecimal? = null,
    val payments: BigDecimal? = null
)

private fun spanishWeekdayInitial(day: DayOfWeek): String = when (day) {
    DayOfWeek.MONDAY -> "L"
    DayOfWeek.TUESDAY -> "M"
    DayOfWeek.WEDNESDAY -> "X"
    DayOfWeek.THURSDAY -> "J"
    DayOfWeek.FRIDAY -> "V"
    DayOfWeek.SATURDAY -> "S"
    DayOfWeek.SUNDAY -> "D"
}

@Composable
private fun ReportSummaryMiniCard(
    title: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(11.dp))
            .background(dornaCardBg())
            .border(1.dp, dornaCardBorder(), RoundedCornerShape(11.dp))
            .padding(10.dp)
    ) {
        Column {
            Text(text = title, color = dornaTextMuted(), fontSize = 9.sp, maxLines = 1)
            Spacer(Modifier.height(4.dp))
            Text(text = value, color = valueColor, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun EmptyChartPlaceholder() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(96.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(dornaCardBorder().copy(alpha = 0.3f)),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "Sin movimientos en este período",
            color = dornaTextMuted(),
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
private fun RealBidirectionalBarChart(points: List<BarChartDatum>) {
    var selectedId by remember(points) { mutableStateOf(points.firstOrNull { it.netValue.signum() != 0 }?.id ?: points.firstOrNull()?.id) }
    val selected = points.find { it.id == selectedId } ?: points.firstOrNull()
    val maxAbs = points.maxOfOrNull { it.netValue.abs() } ?: BigDecimal.ZERO
    val hasNegative = points.any { it.netValue < BigDecimal.ZERO }
    val positiveSlotHeight = 76.dp
    val negativeSlotHeight = if (hasNegative) 64.dp else 0.dp
    val scrollable = points.size > 7

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        val rowModifier = if (scrollable) {
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
        } else {
            Modifier.fillMaxWidth()
        }
        Row(
            modifier = rowModifier,
            horizontalArrangement = if (scrollable) Arrangement.spacedBy(8.dp) else Arrangement.SpaceAround,
            verticalAlignment = Alignment.Top
        ) {
            points.forEach { datum ->
                val ratio = if (maxAbs.signum() == 0) 0f
                else datum.netValue.abs().divide(maxAbs, MathContext.DECIMAL64).toFloat().coerceIn(0f, 1f)
                val isSelected = datum.id == selected?.id
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .then(if (scrollable) Modifier.width(42.dp) else Modifier.weight(1f))
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (isSelected) dornaCardBorder().copy(alpha = 0.35f) else Color.Transparent)
                        .clickable { selectedId = datum.id }
                        .padding(vertical = 4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(positiveSlotHeight),
                        contentAlignment = Alignment.BottomCenter
                    ) {
                        if (datum.netValue > BigDecimal.ZERO && ratio > 0f) {
                            Box(
                                modifier = Modifier
                                    .width(18.dp)
                                    .height(positiveSlotHeight * ratio)
                                    .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                                    .background(DornaFigmaGreen)
                            )
                        }
                    }
                    HorizontalDivider(color = dornaDivider(), thickness = 1.dp)
                    if (hasNegative) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(negativeSlotHeight),
                            contentAlignment = Alignment.TopCenter
                        ) {
                            if (datum.netValue < BigDecimal.ZERO && ratio > 0f) {
                                Box(
                                    modifier = Modifier
                                        .width(18.dp)
                                        .height(negativeSlotHeight * ratio)
                                        .clip(RoundedCornerShape(bottomStart = 4.dp, bottomEnd = 4.dp))
                                        .background(DornaFigmaRed)
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = datum.primaryLabel,
                        color = if (isSelected) dornaAccentBlue() else dornaTextSecondary(),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = datum.secondaryLabel,
                        color = dornaTextMuted(),
                        fontSize = 9.sp,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        if (selected != null) {
            val detailParts = buildList {
                add("${selected.detailTitle}: ${formatExactDecimal(selected.netValue)} €")
                selected.collections?.let { add("Cobros +${formatExactDecimal(it)} €") }
                selected.payments?.let { add("Pagos -${formatExactDecimal(it)} €") }
            }
            Text(
                text = detailParts.joinToString(" · "),
                color = if (selected.netValue < BigDecimal.ZERO) DornaFigmaRed else dornaTextSecondary(),
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.testTag("reports_daily_selected_detail")
            )
        }
    }
}
