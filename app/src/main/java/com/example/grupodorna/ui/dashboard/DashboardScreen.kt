package com.example.grupodorna.ui.dashboard

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.grupodorna.R
import com.example.grupodorna.core.error.NetworkError
import com.example.grupodorna.core.ui.components.*
import com.example.grupodorna.core.ui.formatExactDecimal
import com.example.grupodorna.core.ui.messageRes
import com.example.grupodorna.core.ui.theme.*
import com.example.grupodorna.domain.model.DailyCashFlowReport
import com.example.grupodorna.domain.model.DashboardDateRange
import com.example.grupodorna.domain.model.DashboardMoney
import com.example.grupodorna.domain.model.DashboardSnapshot
import com.example.grupodorna.domain.model.DashboardSource
import com.example.grupodorna.navigation.AppDestination
import java.math.BigDecimal
import java.math.MathContext

@Composable
internal fun DashboardScreen(
    onOpenModule: (AppDestination) -> Unit,
    modifier: Modifier = Modifier,
    destinations: List<AppDestination> = listOf(AppDestination.MORE),
    companyName: String? = null,
    displayState: DashboardDisplayState = DashboardDisplayState.INTEGRATION_PENDING,
    period: DashboardPeriod = DashboardPeriod.CURRENT_MONTH,
    snapshot: DashboardSnapshot? = null,
    error: NetworkError? = null,
    dailyCashFlowStatus: DirectoryStatus = DirectoryStatus.PENDING,
    dailyCashFlow: DailyCashFlowReport? = null,
    onPeriodChange: (DashboardPeriod) -> Unit = {},
    onRetry: (() -> Unit)? = null,
    onOpenServerMetric: ((ServerDashboardMetric, DashboardDateRange) -> Unit)? = null
) {
    val activeCompany = companyName ?: "Grupo Dorna"

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(dornaBg())
            .testTag("dashboard_screen"),
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Company Selector Box and Refresh Button
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(dornaCardBg())
                        .border(1.dp, dornaCardBorder(), RoundedCornerShape(10.dp))
                        .clickable { onOpenModule(AppDestination.MORE) }
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Empresa: $activeCompany · Sin consolidado",
                                color = dornaTextSecondary(),
                                fontSize = 11.sp
                            )
                            Text(
                                text = activeCompany,
                                color = dornaTextPrimary(),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = "▼",
                            color = dornaTextMuted(),
                            fontSize = 10.sp
                        )
                    }
                }

                if (onRetry != null) {
                    IconButton(
                        onClick = onRetry,
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(dornaCardBg())
                            .border(1.dp, dornaCardBorder(), RoundedCornerShape(10.dp))
                            .testTag("dashboard_refresh")
                    ) {
                        Text(
                            text = "↻",
                            color = DornaFigmaLightBlue,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // Period Selector Tabs
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DashboardPeriod.entries.forEach { p ->
                    val selected = period == p
                    val isEnabled = displayState != DashboardDisplayState.LOADING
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
                            .testTag("dashboard_period_${p.name}")
                            .selectable(
                                selected = selected,
                                enabled = isEnabled,
                                role = Role.Tab,
                                onClick = { if (isEnabled && !selected) onPeriodChange(p) }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(p.titleRes),
                            color = if (selected) Color.White else dornaTextSecondary(),
                            fontSize = 11.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        // Status Messages and Alerts
        when (displayState) {
            DashboardDisplayState.LOADING -> {
                item {
                    Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                        DornaLoadingState()
                    }
                }
            }
            DashboardDisplayState.ERROR -> {
                item {
                    Box(Modifier.fillMaxWidth().padding(horizontal = 18.dp)) {
                        Column {
                            DornaErrorState(
                                message = stringResource(error?.messageRes() ?: R.string.dashboard_error),
                                onRetry = onRetry
                            )
                            if (onRetry != null) {
                                Spacer(Modifier.height(8.dp))
                                TextButton(
                                    onClick = onRetry,
                                    modifier = Modifier.testTag("dashboard_refresh")
                                ) {
                                    Text(
                                        text = stringResource(R.string.dashboard_refresh),
                                        color = DornaFigmaLightBlue,
                                        fontSize = 12.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }
            DashboardDisplayState.EMPTY -> {
                item {
                    Box(Modifier.fillMaxWidth().padding(horizontal = 18.dp)) {
                        DornaEmptyState(
                            title = stringResource(R.string.dashboard_empty),
                            message = stringResource(R.string.dashboard_empty_message)
                        )
                    }
                }
            }
            DashboardDisplayState.NO_PERMISSION -> {
                item {
                    Box(Modifier.fillMaxWidth().padding(horizontal = 18.dp)) {
                        DornaAccessState(message = stringResource(R.string.dashboard_no_permission))
                    }
                }
            }
            DashboardDisplayState.INTEGRATION_PENDING -> {
                item {
                    Box(Modifier.fillMaxWidth().padding(horizontal = 18.dp)) {
                        DornaEmptyState(
                            title = stringResource(R.string.dashboard_pending),
                            message = stringResource(R.string.dashboard_pending_message)
                        )
                    }
                }
            }
            DashboardDisplayState.DATA -> {
                if (snapshot?.source == DashboardSource.DEMONSTRATION) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFF2E1A0F))
                                .border(1.dp, DornaFigmaOrange, RoundedCornerShape(12.dp))
                                .padding(12.dp)
                        ) {
                            Column {
                                Text(
                                    text = "DEMOSTRACIÓN · Datos ficticios",
                                    color = DornaFigmaOrange,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Los datos mostrados no corresponden a una empresa real.",
                                    color = dornaTextMuted(),
                                    fontSize = 11.sp
                                )
                            }
                        }
                    }
                }
            }
        }

        // Server Summary Metrics + Prominent Real Liquidity Chart (when available from server)
        val serverSummary = snapshot?.serverSummary
        if (serverSummary != null && displayState == DashboardDisplayState.DATA) {
            item {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    DashboardServerHeroCard(
                        summary = serverSummary,
                        onOpen = if (onOpenServerMetric != null) {
                            { onOpenServerMetric(ServerDashboardMetric.CUSTOMER_BILLING, serverSummary.dates) }
                        } else null
                    )

                    val fontScale = LocalDensity.current.fontScale
                    if (fontScale < 1.5f) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            DashboardServerCompactCard(
                                summary = serverSummary,
                                metric = ServerDashboardMetric.REGISTERED_RECEIPTS,
                                accentColor = if (dornaIsDark()) DornaFigmaGreen else Color(0xFF0D7A54),
                                onOpen = if (onOpenServerMetric != null) {
                                    { onOpenServerMetric(ServerDashboardMetric.REGISTERED_RECEIPTS, serverSummary.dates) }
                                } else null,
                                modifier = Modifier.weight(1f)
                            )
                            DashboardServerCompactCard(
                                summary = serverSummary,
                                metric = ServerDashboardMetric.REGISTERED_PAYMENTS,
                                accentColor = dornaTextPrimary(),
                                onOpen = if (onOpenServerMetric != null) {
                                    { onOpenServerMetric(ServerDashboardMetric.REGISTERED_PAYMENTS, serverSummary.dates) }
                                } else null,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    } else {
                        DashboardServerMetricCard(
                            summary = serverSummary,
                            metric = ServerDashboardMetric.REGISTERED_RECEIPTS,
                            onOpen = if (onOpenServerMetric != null) {
                                { onOpenServerMetric(ServerDashboardMetric.REGISTERED_RECEIPTS, serverSummary.dates) }
                            } else null
                        )
                        DashboardServerMetricCard(
                            summary = serverSummary,
                            metric = ServerDashboardMetric.REGISTERED_PAYMENTS,
                            onOpen = if (onOpenServerMetric != null) {
                                { onOpenServerMetric(ServerDashboardMetric.REGISTERED_PAYMENTS, serverSummary.dates) }
                            } else null
                        )
                    }

                    // Prominent Real Liquidity Evolution Chart
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(dornaCardBg())
                            .border(1.dp, dornaCardBorder(), RoundedCornerShape(14.dp))
                            .padding(16.dp)
                            .testTag("dashboard_liquidity_chart_card")
                    ) {
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "Evolución de liquidez",
                                        color = dornaTextPrimary(),
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Flujo diario neto realizado (cobros − pagos)",
                                        color = dornaTextMuted(),
                                        fontSize = 11.sp
                                    )
                                }
                            }
                            Spacer(Modifier.height(12.dp))
                            DornaFigmaSparkline(
                                serverSummary = serverSummary,
                                dailyCashFlowStatus = dailyCashFlowStatus,
                                dailyCashFlow = dailyCashFlow,
                                onRetry = onRetry
                            )
                        }
                    }

                    listOf(
                        ServerDashboardMetric.SUPPLIER_BILLING,
                        ServerDashboardMetric.TOTAL_WORKS,
                        ServerDashboardMetric.TOTAL_QUOTES
                    ).forEach { metric ->
                        DashboardServerMetricCard(
                            summary = serverSummary,
                            metric = metric,
                            onOpen = if (onOpenServerMetric != null) {
                                { onOpenServerMetric(metric, serverSummary.dates) }
                            } else null
                        )
                    }
                }
            }
        }

        // Indicator Cards (rendered when serverSummary == null and state is DATA or INTEGRATION_PENDING)
        val showIndicators = serverSummary == null && (displayState == DashboardDisplayState.DATA || displayState == DashboardDisplayState.INTEGRATION_PENDING)
        if (showIndicators) {
            val isDemo = snapshot?.source == DashboardSource.DEMONSTRATION
            val isPending = displayState == DashboardDisplayState.INTEGRATION_PENDING

            // Hero Billing + Receivable / Payable adaptive layout
            item {
                val liquidityMoney = snapshot?.periodBilling ?: snapshot?.moneyFor(DashboardIndicator.PERIOD_BILLING)
                val liquidityText = if (isPending || liquidityMoney == null) "—" else formatDashboardMoney(liquidityMoney)

                val receivableMoney = snapshot?.receivable ?: snapshot?.moneyFor(DashboardIndicator.RECEIVABLE)
                val receivableText = if (isPending || receivableMoney == null) "—" else formatDashboardMoney(receivableMoney)
                val receivableSubtitle = if (isPending || receivableMoney == null) "Pendiente" else "Ver listado"

                val payableMoney = snapshot?.payable ?: snapshot?.moneyFor(DashboardIndicator.PAYABLE)
                val payableText = if (isPending || payableMoney == null) "—" else formatDashboardMoney(payableMoney)
                val payableSubtitle = if (isPending || payableMoney == null) "Pendiente" else "Ver listado"

                val fontScale = LocalDensity.current.fontScale
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp)
                ) {
                    val sideBySide = maxWidth >= 700.dp && fontScale < 1.5f
                    if (sideBySide) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            DashboardHeroBillingCard(
                                liquidityText = liquidityText,
                                hasConfirmedData = !isPending && liquidityMoney != null,
                                isDemo = isDemo,
                                modifier = Modifier.weight(1f)
                            )
                            DashboardReceivablePayableRow(
                                receivableText = receivableText,
                                receivableSubtitle = receivableSubtitle,
                                payableText = payableText,
                                payableSubtitle = payableSubtitle,
                                isDemo = isDemo,
                                onOpenInvoices = { onOpenModule(AppDestination.FACTURAS) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    } else {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            DashboardHeroBillingCard(
                                liquidityText = liquidityText,
                                hasConfirmedData = !isPending && liquidityMoney != null,
                                isDemo = isDemo,
                                modifier = Modifier.fillMaxWidth()
                            )
                            DashboardReceivablePayableRow(
                                receivableText = receivableText,
                                receivableSubtitle = receivableSubtitle,
                                payableText = payableText,
                                payableSubtitle = payableSubtitle,
                                isDemo = isDemo,
                                onOpenInvoices = { onOpenModule(AppDestination.FACTURAS) },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }

            // Operations KPI Row: ACTIVE_WORKS & OPEN_QUOTES (stacks at large font >= 1.5x for reading width)
            item {
                val worksCount = if (isPending) "—" else snapshot?.activeWorks?.toString() ?: "—"
                val quotesCount = if (isPending) "—" else snapshot?.openQuotes?.toString() ?: "—"
                val opsFontScale = LocalDensity.current.fontScale

                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp)
                ) {
                    val opsSideBySide = maxWidth >= 320.dp && opsFontScale < 1.5f
                    if (opsSideBySide) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            DashboardOperationKpiCard(
                                title = stringResource(R.string.dashboard_active_works),
                                countText = worksCount,
                                isDemo = isDemo,
                                tag = "dashboard_indicator_ACTIVE_WORKS",
                                onOpen = { onOpenModule(AppDestination.OBRAS) },
                                modifier = Modifier.weight(1f)
                            )
                            DashboardOperationKpiCard(
                                title = stringResource(R.string.dashboard_open_quotes),
                                countText = quotesCount,
                                isDemo = isDemo,
                                tag = "dashboard_indicator_OPEN_QUOTES",
                                onOpen = { onOpenModule(AppDestination.PRESUPUESTOS) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    } else {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            DashboardOperationKpiCard(
                                title = stringResource(R.string.dashboard_active_works),
                                countText = worksCount,
                                isDemo = isDemo,
                                tag = "dashboard_indicator_ACTIVE_WORKS",
                                onOpen = { onOpenModule(AppDestination.OBRAS) },
                                modifier = Modifier.fillMaxWidth()
                            )
                            DashboardOperationKpiCard(
                                title = stringResource(R.string.dashboard_open_quotes),
                                countText = quotesCount,
                                isDemo = isDemo,
                                tag = "dashboard_indicator_OPEN_QUOTES",
                                onOpen = { onOpenModule(AppDestination.PRESUPUESTOS) },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }

            // Evolución de liquidez: ACTIVITY Card with Sparkline
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(dornaCardBg())
                        .border(1.dp, dornaCardBorder(), RoundedCornerShape(14.dp))
                        .padding(16.dp)
                        .testTag("dashboard_indicator_ACTIVITY")
                ) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "Evolución de liquidez",
                                    color = dornaTextPrimary(),
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = "Solo movimientos realizados",
                                    color = dornaTextMuted(),
                                    fontSize = 11.sp
                                )
                            }
                            val activityLabel = when {
                                isPending -> "Pendiente"
                                snapshot?.activitySummary != null -> snapshot.activitySummary
                                else -> "No disponible"
                            }
                            Text(
                                text = activityLabel,
                                color = dornaTextMuted(),
                                fontSize = 10.sp
                            )
                        }

                        Spacer(Modifier.height(16.dp))

                        DornaFigmaSparkline()
                    }
                }
            }

            // Próximos vencimientos section: UPCOMING_DUE_DATES & OVERDUE_INVOICES
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Próximos vencimientos",
                            color = dornaTextPrimary(),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Ver todos",
                            color = DornaFigmaLightBlue,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.clickable { onOpenModule(AppDestination.FACTURAS) }
                        )
                    }

                    Spacer(Modifier.height(10.dp))

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(dornaCardBg())
                            .border(1.dp, dornaCardBorder(), RoundedCornerShape(14.dp))
                            .padding(14.dp)
                    ) {
                        val upcoming = if (isPending) null else snapshot?.upcomingDueDates
                        val overdue = if (isPending) null else snapshot?.overdueInvoices

                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            // UPCOMING_DUE_DATES indicator item
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("dashboard_indicator_UPCOMING_DUE_DATES"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(DornaFigmaOrange)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Facturas con vencimiento próximo",
                                        color = dornaTextPrimary(),
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = if (isPending || upcoming == null) "Pendiente"
                                               else "$upcoming vencimiento(s)",
                                        color = dornaTextMuted(),
                                        fontSize = 11.sp
                                    )
                                }
                                Text(
                                    text = upcoming?.toString() ?: "—",
                                    color = dornaTextPrimary(),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            HorizontalDivider(color = dornaDivider(), thickness = 0.8.dp)

                            // OVERDUE_INVOICES indicator item
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("dashboard_indicator_OVERDUE_INVOICES"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(DornaFigmaRed)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Facturas vencidas",
                                        color = dornaTextPrimary(),
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = if (isPending || overdue == null) "Pendiente"
                                               else "$overdue vencida(s)",
                                        color = dornaTextMuted(),
                                        fontSize = 11.sp
                                    )
                                }
                                Text(
                                    text = overdue?.toString() ?: "—",
                                    color = dornaTextPrimary(),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            // Quick navigation link to "Más"
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp),
                    contentAlignment = Alignment.CenterEnd
                ) {
                    TextButton(onClick = { onOpenModule(AppDestination.MORE) }) {
                        Text(
                            text = "Más",
                            color = DornaFigmaLightBlue,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }


    }
}

@Composable
private fun DashboardOperationKpiCard(
    title: String,
    countText: String,
    isDemo: Boolean,
    tag: String,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(dornaCardBg())
            .border(1.dp, dornaCardBorder(), RoundedCornerShape(14.dp))
            .padding(14.dp)
            .testTag(tag)
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    color = dornaTextSecondary(),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium
                )
                Icon(
                    painter = painterResource(R.drawable.ic_chevron_right),
                    contentDescription = null,
                    tint = DornaFigmaLightBlue,
                    modifier = Modifier.size(14.dp).clickable(onClick = onOpen)
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = countText,
                color = dornaTextPrimary(),
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold
            )
            if (isDemo) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Dato de demostración",
                    color = DornaFigmaOrange,
                    fontSize = 9.sp
                )
            }
        }
    }
}

@Composable
private fun DashboardHeroBillingCard(
    liquidityText: String,
    hasConfirmedData: Boolean,
    isDemo: Boolean,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(Color(0xFF0F2B48), Color(0xFF163A64))
                )
            )
            .border(1.dp, Color(0xFF1E4B7A), RoundedCornerShape(16.dp))
            .padding(18.dp)
            .testTag("dashboard_indicator_PERIOD_BILLING")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Facturación del período",
                    color = Color(0xFFBDD0E0),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = if (hasConfirmedData) "Real" else "Pendiente",
                    color = Color(0xFFA9BDCE),
                    fontSize = 11.sp
                )
            }

            Spacer(Modifier.height(8.dp))

            Text(
                text = liquidityText,
                color = Color.White,
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.5).sp
            )

            Spacer(Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (hasConfirmedData) "Importe confirmado por el servidor" else "Sin datos confirmados del servidor",
                    color = Color(0xFFA9BDCE),
                    fontSize = 11.sp
                )
                if (isDemo) {
                    Text(
                        text = "Dato de demostración",
                        color = DornaFigmaOrange,
                        fontSize = 10.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun DashboardReceivablePayableRow(
    receivableText: String,
    receivableSubtitle: String,
    payableText: String,
    payableSubtitle: String,
    isDemo: Boolean,
    onOpenInvoices: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(14.dp))
                .background(dornaCardBg())
                .border(1.dp, dornaCardBorder(), RoundedCornerShape(14.dp))
                .padding(14.dp)
                .testTag("dashboard_indicator_RECEIVABLE")
        ) {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Por cobrar",
                        color = dornaTextSecondary(),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Icon(
                        painter = painterResource(R.drawable.ic_chevron_right),
                        contentDescription = null,
                        tint = DornaFigmaLightBlue,
                        modifier = Modifier.size(14.dp).clickable(onClick = onOpenInvoices)
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = receivableText,
                    color = dornaTextPrimary(),
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = receivableSubtitle,
                    color = dornaTextMuted(),
                    fontSize = 11.sp
                )
                if (isDemo) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "Dato de demostración",
                        color = DornaFigmaOrange,
                        fontSize = 9.sp
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(14.dp))
                .background(dornaCardBg())
                .border(1.dp, dornaCardBorder(), RoundedCornerShape(14.dp))
                .padding(14.dp)
                .testTag("dashboard_indicator_PAYABLE")
        ) {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Por pagar",
                        color = dornaTextSecondary(),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Icon(
                        painter = painterResource(R.drawable.ic_chevron_right),
                        contentDescription = null,
                        tint = DornaFigmaLightBlue,
                        modifier = Modifier.size(14.dp).clickable(onClick = onOpenInvoices)
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = payableText,
                    color = dornaTextPrimary(),
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = payableSubtitle,
                    color = dornaTextMuted(),
                    fontSize = 11.sp
                )
                if (isDemo) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "Dato de demostración",
                        color = DornaFigmaOrange,
                        fontSize = 9.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun DashboardServerHeroCard(
    summary: com.example.grupodorna.domain.model.DashboardServerSummary,
    onOpen: (() -> Unit)?
) {
    val title = stringResource(ServerDashboardMetric.CUSTOMER_BILLING.titleRes)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Brush.linearGradient(colors = listOf(Color(0xFF0F2B48), Color(0xFF163A64))))
            .border(1.dp, Color(0xFF1E4B7A), RoundedCornerShape(16.dp))
            .padding(18.dp)
            .testTag("dashboard_server_${ServerDashboardMetric.CUSTOMER_BILLING.name}")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    color = Color(0xFFD0DFEE),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = "${summary.dates.from} — ${summary.dates.to}",
                    color = Color(0xFFB5C9DC),
                    fontSize = 10.sp
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = formatDashboardMoney(DashboardMoney(summary.customerBilling.total, null)),
                color = Color.White,
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.5).sp
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.dashboard_invoice_count, summary.customerBilling.invoices),
                color = Color(0xFFD0DFEE),
                fontSize = 12.sp
            )
            Text(
                text = stringResource(R.string.dashboard_currency_unknown),
                color = Color(0xFFB5C9DC),
                fontSize = 10.sp
            )
            if (onOpen != null) {
                Spacer(Modifier.height(6.dp))
                TextButton(
                    onClick = onOpen,
                    contentPadding = PaddingValues(horizontal = 0.dp, vertical = 2.dp),
                    modifier = Modifier.testTag("dashboard_open_${ServerDashboardMetric.CUSTOMER_BILLING.name}")
                ) {
                    Text(
                        text = "${stringResource(R.string.client_open)}: $title",
                        color = Color(0xFF93C5FD),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
private fun DashboardServerCompactCard(
    summary: com.example.grupodorna.domain.model.DashboardServerSummary,
    metric: ServerDashboardMetric,
    accentColor: Color,
    onOpen: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    val title = stringResource(metric.titleRes)
    val amountText = when (metric) {
        ServerDashboardMetric.REGISTERED_RECEIPTS -> formatDashboardMoney(DashboardMoney(summary.receipts.amount, null))
        ServerDashboardMetric.REGISTERED_PAYMENTS -> formatDashboardMoney(DashboardMoney(summary.payments.amount, null))
        else -> "—"
    }
    val countText = when (metric) {
        ServerDashboardMetric.REGISTERED_RECEIPTS -> stringResource(R.string.dashboard_movement_count, summary.receipts.movements)
        ServerDashboardMetric.REGISTERED_PAYMENTS -> stringResource(R.string.dashboard_movement_count, summary.payments.movements)
        else -> ""
    }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(dornaCardBg())
            .border(1.dp, dornaCardBorder(), RoundedCornerShape(14.dp))
            .padding(14.dp)
            .testTag("dashboard_server_${metric.name}")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = title,
                color = dornaTextSecondary(),
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = amountText,
                color = accentColor,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = countText,
                color = dornaTextMuted(),
                fontSize = 11.sp
            )
            if (onOpen != null) {
                TextButton(
                    onClick = onOpen,
                    contentPadding = PaddingValues(horizontal = 0.dp, vertical = 0.dp),
                    modifier = Modifier.testTag("dashboard_open_${metric.name}")
                ) {
                    Text(
                        text = "${stringResource(R.string.client_open)}: $title",
                        color = dornaAccentBlue(),
                        fontSize = 11.sp,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

/**
 * Real daily liquidity evolution line/area chart backed by /flujo-caja-diario.
 */
@Composable
private fun DornaFigmaSparkline(
    serverSummary: com.example.grupodorna.domain.model.DashboardServerSummary? = null,
    billing: DashboardMoney? = null,
    dailyCashFlowStatus: DirectoryStatus = DirectoryStatus.PENDING,
    dailyCashFlow: DailyCashFlowReport? = null,
    onRetry: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val isSummaryEmpty = serverSummary != null &&
        serverSummary.customerBilling.invoices == 0L &&
        serverSummary.supplierBilling.invoices == 0L &&
        serverSummary.receipts.movements == 0L &&
        serverSummary.payments.movements == 0L

    val dates = serverSummary?.dates
    val dateRangeLabel = if (dates != null) "${dates.from} — ${dates.to}" else "Período actual"
    val isDark = dornaIsDark()
    val strokeColor = if (isDark) DornaFigmaLightBlue else DornaFigmaBlue
    val negativeColor = if (isDark) DornaFigmaRed else Color(0xFFDC2626)
    val gridColor = dornaDivider()

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Flujo diario neto (€)",
                color = dornaAccentBlue(),
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = dateRangeLabel,
                color = dornaTextMuted(),
                fontSize = 10.sp
            )
        }
        Spacer(Modifier.height(10.dp))

        when {
            dailyCashFlowStatus == DirectoryStatus.LOADING -> {
                Box(
                    modifier = Modifier.fillMaxWidth().height(110.dp),
                    contentAlignment = Alignment.Center
                ) { DornaLoadingState() }
            }
            dailyCashFlowStatus == DirectoryStatus.ERROR -> {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "No se pudo cargar la evolución diaria desde el servidor.",
                        color = negativeColor,
                        fontSize = 12.sp
                    )
                    if (onRetry != null) {
                        OutlinedButton(onClick = onRetry) { Text(stringResource(R.string.action_retry)) }
                    }
                }
            }
            dailyCashFlowStatus == DirectoryStatus.DENIED -> {
                Text(
                    text = "Evolución diaria no autorizada para los permisos actuales.",
                    color = dornaTextSecondary(),
                    fontSize = 12.sp
                )
            }
            dailyCashFlow != null && dailyCashFlow.days.isNotEmpty() -> {
                val allZero = dailyCashFlow.days.all {
                    it.collectionMovements == 0L && it.paymentMovements == 0L && it.netFlow.compareTo(BigDecimal.ZERO) == 0
                }
                if (allZero || isSummaryEmpty) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(92.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(dornaCardBorder().copy(alpha = 0.35f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Sin movimientos en este período",
                            color = dornaTextSecondary(),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                } else {
                    val values = dailyCashFlow.days.map { it.netFlow.toFloat() }
                    val minVal = minOf(0f, values.minOrNull() ?: 0f)
                    val maxVal = maxOf(0f, values.maxOrNull() ?: 0f)
                    val span = (maxVal - minVal).takeIf { it > 0.01f } ?: 1f

                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(116.dp)
                            .testTag("dashboard_liquidity_canvas")
                    ) {
                        val padV = 10.dp.toPx()
                        val padH = 6.dp.toPx()
                        val w = (size.width - padH * 2).coerceAtLeast(1f)
                        val h = (size.height - padV * 2).coerceAtLeast(1f)
                        val zeroY = padV + h * ((maxVal - 0f) / span)

                        // Baseline y = 0
                        drawLine(
                            color = gridColor,
                            start = Offset(padH, zeroY),
                            end = Offset(padH + w, zeroY),
                            strokeWidth = 1.2.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
                        )

                        val pts = values.mapIndexed { idx, v ->
                            val x = if (values.size == 1) padH + w / 2f else padH + w * idx / (values.size - 1).toFloat()
                            val y = padV + h * ((maxVal - v) / span)
                            Offset(x, y)
                        }

                        if (pts.size >= 2) {
                            val areaPath = Path().apply {
                                moveTo(pts.first().x, zeroY)
                                lineTo(pts.first().x, pts.first().y)
                                for (i in 1 until pts.size) {
                                    val prev = pts[i - 1]
                                    val cur = pts[i]
                                    val midX = (prev.x + cur.x) / 2f
                                    cubicTo(midX, prev.y, midX, cur.y, cur.x, cur.y)
                                }
                                lineTo(pts.last().x, zeroY)
                                close()
                            }
                            drawPath(
                                path = areaPath,
                                brush = Brush.verticalGradient(
                                    colors = listOf(strokeColor.copy(alpha = 0.28f), strokeColor.copy(alpha = 0.02f)),
                                    startY = padV,
                                    endY = padV + h
                                )
                            )
                            val linePath = Path().apply {
                                moveTo(pts.first().x, pts.first().y)
                                for (i in 1 until pts.size) {
                                    val prev = pts[i - 1]
                                    val cur = pts[i]
                                    val midX = (prev.x + cur.x) / 2f
                                    cubicTo(midX, prev.y, midX, cur.y, cur.x, cur.y)
                                }
                            }
                            drawPath(
                                path = linePath,
                                color = strokeColor,
                                style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                            )
                        }
                        pts.forEachIndexed { idx, pt ->
                            val v = values[idx]
                            if (v != 0f || pts.size <= 10) {
                                drawCircle(
                                    color = if (v < 0f) negativeColor else strokeColor,
                                    radius = if (v != 0f) 3.2.dp.toPx() else 2.dp.toPx(),
                                    center = pt
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(6.dp))
                    val firstDate = dailyCashFlow.days.first().date.takeLast(5)
                    val midDate = dailyCashFlow.days[dailyCashFlow.days.size / 2].date.takeLast(5)
                    val lastDate = dailyCashFlow.days.last().date.takeLast(5)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(text = firstDate, color = dornaTextMuted(), fontSize = 10.sp)
                        Text(text = midDate, color = dornaTextMuted(), fontSize = 10.sp)
                        Text(text = lastDate, color = dornaTextMuted(), fontSize = 10.sp)
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Cobros: +${formatExactDecimal(dailyCashFlow.totals.collections)} €",
                            color = if (isDark) DornaFigmaGreen else Color(0xFF0D7A54),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Pagos: -${formatExactDecimal(dailyCashFlow.totals.payments)} €",
                            color = dornaTextSecondary(),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
            isSummaryEmpty -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(84.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(dornaCardBorder().copy(alpha = 0.35f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Sin movimientos en este período",
                        color = dornaTextSecondary(),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
            else -> {
                val summaryText = if (serverSummary != null) {
                    val net = serverSummary.receipts.amount.subtract(serverSummary.payments.amount)
                    "Cobros: ${formatExactDecimal(serverSummary.receipts.amount)} € · " +
                        "Pagos: ${formatExactDecimal(serverSummary.payments.amount)} € · " +
                        "Neto: ${formatExactDecimal(net)} €"
                } else {
                    "Serie diaria detallada disponible en Informes"
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(dornaCardBorder().copy(alpha = 0.25f))
                        .padding(horizontal = 12.dp, vertical = 14.dp)
                ) {
                    Text(
                        text = summaryText,
                        color = dornaTextSecondary(),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}
