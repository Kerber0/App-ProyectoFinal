package com.example.grupodorna.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import androidx.navigation.compose.*
import com.example.grupodorna.R
import com.example.grupodorna.core.ui.components.*
import com.example.grupodorna.core.ui.theme.DornaDimensions
import com.example.grupodorna.core.ui.DornaUiStatus
import com.example.grupodorna.core.ui.uiSemantics
import com.example.grupodorna.domain.model.SessionState
import com.example.grupodorna.domain.model.AuthFailure
import com.example.grupodorna.ui.auth.messageRes
import com.example.grupodorna.ui.ModulePlaceholderScreen
import com.example.grupodorna.ui.ModuleMenuScreen
import com.example.grupodorna.ui.dashboard.DashboardScreen
import com.example.grupodorna.ui.splash.SplashScreen
import com.example.grupodorna.ui.profile.UserProfileScreen
import com.example.grupodorna.ui.settings.SettingsScreen
import com.example.grupodorna.ui.session.CompanySessionUiState
import com.example.grupodorna.domain.model.ThemeMode
import com.example.grupodorna.domain.model.isValid

@Composable
fun DornaNavigation(
    sessionState: SessionState,
    loginContent: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController(),
    onLogout: () -> Unit = {},
    sessionFailure: AuthFailure? = null,
    isContextReady: Boolean = true,
    companyName: String? = null,
    canChangeCompany: Boolean = false,
    onChangeCompany: () -> Unit = {},
    isDarkTheme: Boolean = false,
    onToggleTheme: () -> Unit = {},
    userName: String? = null,
    userRole: String? = null,
    permittedCompanies: List<com.example.grupodorna.domain.model.Company> = emptyList(),
    allowedDestinations: Set<AppDestination> = ModuleNavigation.contextDestinations,
    dashboardContent: (@Composable (onOpenModule: (AppDestination) -> Unit, destinations: List<AppDestination>,
        onOpenMetric: (com.example.grupodorna.domain.model.DashboardDrilldown) -> Unit) -> Unit)? = null,
    clientsContent: (@Composable (onHome: () -> Unit) -> Unit)? = null,
    onClientsBack: () -> Boolean = { false },
    suppliersContent: (@Composable (onHome: () -> Unit) -> Unit)? = null,
    onSuppliersBack: () -> Boolean = { false },
    worksContent: (@Composable (onHome: () -> Unit, onOpenQuote: (Long, Long) -> Unit,
        onOpenDocuments: (Long) -> Unit) -> Unit)? = null,
    onWorksBack: () -> Boolean = { false },
    quotesContent: (@Composable (onHome: () -> Unit) -> Unit)? = null,
    onQuotesBack: () -> Boolean = { false },
    hasExternalWorkQuote: () -> Boolean = { false },
    prepareWorkQuote: (Long, Long) -> Boolean = { _, _ -> false },
    ordersContent: (@Composable (onHome: () -> Unit) -> Unit)? = null,
    onOrdersBack: () -> Boolean = { false },
    deliveryContent: (@Composable (onHome: () -> Unit, onOpenInvoice: (com.example.grupodorna.domain.model.InvoiceType, Long) -> Unit) -> Unit)? = null,
    onDeliveryBack: () -> Boolean = { false },
    invoicesContent: (@Composable (onHome: () -> Unit, onExternalBack: () -> Unit) -> Unit)? = null,
    onInvoicesBack: () -> Boolean = { false },
    hasExternalInvoice: () -> Boolean = { false },
    prepareInvoice: (com.example.grupodorna.domain.model.InvoiceType, Long) -> Boolean = { _, _ -> false },
    currentCompanyId: Long? = null,
    onSelectReportCompany: (Long) -> Unit = {},
    prepareReportDrilldown: (com.example.grupodorna.domain.model.ReportDrilldown) -> Boolean = { false },
    restoreReport: (com.example.grupodorna.domain.model.ReportDrilldown) -> Unit = {},
    pendingReportTarget: com.example.grupodorna.domain.model.ReportDrilldown? = null,
    reportReturnTarget: com.example.grupodorna.domain.model.ReportDrilldown? = null,
    onQueueReportTarget: (com.example.grupodorna.domain.model.ReportDrilldown, Boolean) -> Unit = { _, _ -> },
    onReportTargetPrepared: () -> Unit = {},
    onReportReturnConsumed: () -> Unit = {},
    employeesContent: (@Composable (onHome: () -> Unit) -> Unit)? = null,
    onEmployeesBack: () -> Boolean = { false },
    vehiclesContent: (@Composable (onHome: () -> Unit) -> Unit)? = null,
    absencesContent: (@Composable (onHome: () -> Unit) -> Unit)? = null,
    onAbsencesBack: () -> Boolean = { false },
    documentsContent: (@Composable (onHome: () -> Unit) -> Unit)? = null,
    hasExternalWorkDocuments: () -> Boolean = { false },
    prepareWorkDocuments: (Long) -> Boolean = { false },
    onDocumentsBack: () -> Boolean = { false },
    reportsContent: (@Composable (onHome: () -> Unit,
        onRelated: (com.example.grupodorna.domain.model.ReportRelatedSource) -> Unit,
        onDrilldown: (com.example.grupodorna.domain.model.ReportDrilldown) -> Unit) -> Unit)? = null,
    treasuryContent: (@Composable (section: com.example.grupodorna.domain.model.TreasurySection, onHome: () -> Unit,
        onOpenInvoice: (com.example.grupodorna.domain.model.InvoiceType, Long) -> Unit) -> Unit)? = null,
    forecastContent: (@Composable (onHome: () -> Unit,
        onOpenInvoice: (com.example.grupodorna.domain.model.InvoiceType, Long) -> Unit) -> Unit)? = null,
    onTreasuryBack: () -> Boolean = { false },
    hasExternalTreasury: () -> Boolean = { false },
    profileContent: @Composable (onSettings: () -> Unit) -> Unit = { settings ->
        UserProfileScreen(CompanySessionUiState(isLoading = false), settings, {}, onLogout)
    },
    settingsContent: @Composable (onProfile: () -> Unit, onHome: () -> Unit) -> Unit = { profile, home ->
        SettingsScreen(ThemeMode.SYSTEM, {}, profile, home)
    },
    connectivityContent: (@Composable () -> Unit)? = null,
    privateContent: @Composable (content: @Composable () -> Unit) -> Unit = { it() }
) {
    val entry by navController.currentBackStackEntryAsState()
    val current = AppDestination.entries.firstOrNull { it.route == entry?.destination?.route }
        ?: AppDestination.SPLASH
    val signedIn = sessionState == SessionState.SIGNED_IN
    val sessionSemantics = DirectoryStatus.PENDING.uiSemantics(sessionState, sessionFailure)
    val showMainNavigation = signedIn && isContextReady && current != AppDestination.SPLASH && current != AppDestination.LOGIN
    val navigateTo: (AppDestination) -> Unit = { destination ->
        if (signedIn && (isContextReady || destination in ModuleNavigation.personalDestinations || destination == AppDestination.DASHBOARD)) {
            // Home remains a safe return to the company gate even without a selected company.
            navController.openMainDestination(destination, if (destination == AppDestination.DASHBOARD)
                allowedDestinations + AppDestination.DASHBOARD else allowedDestinations)
        }
    }
    var invoiceOriginRoute by rememberSaveable { mutableStateOf<String?>(null) }
    val returnFromExternalInvoice: () -> Unit = {
        val origin = AppDestination.entries.firstOrNull { it.route == invoiceOriginRoute }
            ?.takeIf { it in allowedDestinations }
            ?: AppDestination.DASHBOARD
        invoiceOriginRoute = null
        navigateTo(origin)
    }
    val openInvoice: (com.example.grupodorna.domain.model.InvoiceType, Long) -> Unit = { type, id ->
        if (current != AppDestination.FACTURAS && prepareInvoice(type, id)) {
            invoiceOriginRoute = current.route
            navigateTo(AppDestination.FACTURAS)
        }
    }
    val openWorkQuote: (Long, Long) -> Unit = { work, quote ->
        if (current == AppDestination.OBRAS && AppDestination.PRESUPUESTOS in allowedDestinations &&
            prepareWorkQuote(work, quote)) navigateTo(AppDestination.PRESUPUESTOS)
    }
    val openWorkDocuments: (Long) -> Unit = { work ->
        if (current == AppDestination.OBRAS && AppDestination.DOCUMENTOS in allowedDestinations &&
            prepareWorkDocuments(work)) navigateTo(AppDestination.DOCUMENTOS)
    }
    val reportDestination: (com.example.grupodorna.domain.model.ReportDrilldown) -> AppDestination = { target ->
        when(target.source) {
            com.example.grupodorna.domain.model.ReportDocumentSource.COLLECTIONS -> AppDestination.COBROS
            com.example.grupodorna.domain.model.ReportDocumentSource.PAYMENTS -> AppDestination.PAGOS
            else -> AppDestination.FACTURAS
        }
    }
    val openReportTarget: (com.example.grupodorna.domain.model.ReportDrilldown) -> Unit = { target ->
        if(target.isValid()) {
            if(currentCompanyId!=target.companyId) {
                onQueueReportTarget(target,true)
                onSelectReportCompany(target.companyId)
            } else if(prepareReportDrilldown(target)) {
                onQueueReportTarget(target,false)
                navigateTo(reportDestination(target))
            }
        }
    }
    val returnToReport: () -> Unit = {
        val target = reportReturnTarget
        if (target?.origin == com.example.grupodorna.domain.model.ReportOrigin.DASHBOARD) {
            onReportReturnConsumed(); navigateTo(AppDestination.DASHBOARD)
        } else {
            target?.let(restoreReport)
            onReportReturnConsumed(); navigateTo(AppDestination.INFORMES)
        }
    }
    LaunchedEffect(currentCompanyId,pendingReportTarget,allowedDestinations) {
        val target=pendingReportTarget
        if(target!=null && currentCompanyId==target.companyId) {
            if(prepareReportDrilldown(target)) {
                onReportTargetPrepared(); navigateTo(reportDestination(target))
            } else onReportReturnConsumed()
        }
    }
    val openDashboardTarget: (com.example.grupodorna.domain.model.DashboardDrilldown) -> Unit = { target ->
        if (target.isValid() && target.companyId == currentCompanyId) when (target.resource) {
            com.example.grupodorna.domain.model.DashboardResource.CLIENT_INVOICES,
            com.example.grupodorna.domain.model.DashboardResource.SUPPLIER_INVOICES,
            com.example.grupodorna.domain.model.DashboardResource.COLLECTIONS,
            com.example.grupodorna.domain.model.DashboardResource.PAYMENTS -> {
                val source = when (target.resource) {
                    com.example.grupodorna.domain.model.DashboardResource.CLIENT_INVOICES ->
                        com.example.grupodorna.domain.model.ReportDocumentSource.CLIENT_INVOICES
                    com.example.grupodorna.domain.model.DashboardResource.SUPPLIER_INVOICES ->
                        com.example.grupodorna.domain.model.ReportDocumentSource.SUPPLIER_INVOICES
                    com.example.grupodorna.domain.model.DashboardResource.COLLECTIONS ->
                        com.example.grupodorna.domain.model.ReportDocumentSource.COLLECTIONS
                    else -> com.example.grupodorna.domain.model.ReportDocumentSource.PAYMENTS
                }
                openReportTarget(com.example.grupodorna.domain.model.ReportDrilldown(target.companyId, source,
                    target.from, target.until, com.example.grupodorna.domain.model.ReportScope.COMPANY,
                    com.example.grupodorna.domain.model.ReportOrigin.DASHBOARD))
            }
            com.example.grupodorna.domain.model.DashboardResource.WORKS ->
                if (AppDestination.OBRAS in allowedDestinations) navigateTo(AppDestination.OBRAS)
            com.example.grupodorna.domain.model.DashboardResource.QUOTES ->
                if (AppDestination.PRESUPUESTOS in allowedDestinations) navigateTo(AppDestination.PRESUPUESTOS)
        }
    }
    val consumeDetailBack = {
        when (current) {
            AppDestination.CLIENTES -> onClientsBack()
            AppDestination.PROVEEDORES -> onSuppliersBack()
            AppDestination.OBRAS -> onWorksBack()
            AppDestination.PRESUPUESTOS -> {
                val external = hasExternalWorkQuote()
                val consumed = onQuotesBack()
                if (consumed && external) navigateTo(AppDestination.OBRAS)
                consumed
            }
            AppDestination.PEDIDOS -> onOrdersBack()
            AppDestination.ALBARANES -> onDeliveryBack()
            AppDestination.FACTURAS -> {
                val external = hasExternalInvoice()
                val consumed = onInvoicesBack()
                if (consumed && external) {
                    if(invoiceOriginRoute!=null) returnFromExternalInvoice() else returnToReport()
                }
                consumed
            }
            AppDestination.COBROS, AppDestination.PAGOS -> {
                val external=hasExternalTreasury(); val consumed=onTreasuryBack()
                if(consumed && external) returnToReport()
                consumed
            }
            AppDestination.EMPLEADOS -> onEmployeesBack()
            AppDestination.AUSENCIAS -> onAbsencesBack()
            AppDestination.DOCUMENTOS -> {
                val external = hasExternalWorkDocuments()
                val consumed = onDocumentsBack()
                if (consumed && external) navigateTo(AppDestination.OBRAS)
                consumed
            }
            else -> false
        }
    }

    BoxWithConstraints(modifier.fillMaxSize()) {
        val expanded = maxWidth >= DornaDimensions.mediumWidth
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                if (sessionState != SessionState.CHECKING && current != AppDestination.SPLASH && current != AppDestination.LOGIN) {
                    val (screenTitle, screenSubtitle) = when (current) {
                        AppDestination.DASHBOARD -> {
                            val greetingName = when {
                                !userName.isNullOrBlank() && userName.contains("@") ->
                                    userName.substringBefore("@").replaceFirstChar { it.uppercase() }
                                !userName.isNullOrBlank() -> userName
                                else -> "Carlos"
                            }
                            val roleLabel = userRole?.takeIf { it.isNotBlank() }?.let { role ->
                                role.replace('_', ' ').lowercase().replaceFirstChar { it.uppercase() }
                            }
                            val sub = listOfNotNull(roleLabel, companyName ?: stringResource(R.string.company_not_selected))
                                .joinToString(" · ")
                            "Buenos días, $greetingName" to sub
                        }
                        AppDestination.FACTURAS -> "Facturas" to "Consulta y seguimiento"
                        AppDestination.OBRAS -> "Obras" to (companyName ?: "Proyectos y obras")
                        AppDestination.INFORMES -> "Informes" to "Análisis financiero"
                        AppDestination.VEHICULOS -> "Vehículos" to (companyName ?: "Flota")
                        AppDestination.MORE -> "Más" to "Gestión y configuración"
                        else -> stringResource(current.titleRes) to companyName
                    }
                    if (signedIn) DornaContextTopBar(
                        screenTitle = screenTitle,
                        companyName = companyName.takeIf { isContextReady },
                        canChangeCompany = canChangeCompany && isContextReady,
                        onChangeCompany = onChangeCompany,
                        onProfile = { navigateTo(AppDestination.PROFILE) },
                        onLogout = onLogout,
                        profileEnabled = AppDestination.PROFILE in allowedDestinations,
                        isDarkTheme = isDarkTheme,
                        onToggleTheme = onToggleTheme,
                        screenSubtitle = screenSubtitle,
                        onBack = if (current in AppDestination.modules)
                            ({ if (!consumeDetailBack()) navigateTo(AppDestination.DASHBOARD) }) else null
                    ) else DornaTopBar(title = stringResource(R.string.nav_login))
                }
            },
            bottomBar = {
                if (showMainNavigation && !expanded)
                    DornaPrimaryNavigation(current, allowedDestinations, false, navigateTo)
            }
        ) { padding ->
            Row(Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding)) {
                if (showMainNavigation && expanded)
                    DornaPrimaryNavigation(current, allowedDestinations, true, navigateTo)
                Column(Modifier.weight(1f).fillMaxHeight()) {
                    if(signedIn) connectivityContent?.invoke()
                    if (sessionSemantics.status == DornaUiStatus.SESSION_EXPIRED) {
                        DornaAccessState(expiredSession = true)
                    } else sessionFailure?.takeUnless { it == AuthFailure.SESSION_EXPIRED }?.let {
                        Text(stringResource(it.messageRes()), modifier = Modifier.padding(16.dp),
                            color = MaterialTheme.colorScheme.error)
                    }
                    Box(Modifier.weight(1f).fillMaxWidth().testTag("destination_viewport"),
                        contentAlignment = Alignment.TopCenter) {
                    NavHost(navController, startDestination = AppDestination.SPLASH.route,
                        modifier = Modifier.widthIn(max = DornaDimensions.contentMaxWidth)
                            .fillMaxSize().testTag("destination_content")) {
                        composable(AppDestination.SPLASH.route) { SplashScreen() }
                        composable(AppDestination.LOGIN.route) {
                            if (sessionState == SessionState.SIGNED_OUT) loginContent() else DornaLoadingState()
                        }
                        (listOf(AppDestination.DASHBOARD) + AppDestination.modules).forEach { destination ->
                            composable(destination.route) {
                                if (signedIn && destination in ModuleNavigation.personalDestinations && destination in allowedDestinations) {
                                    when (destination) {
                                        AppDestination.PROFILE -> profileContent { navigateTo(AppDestination.SETTINGS) }
                                        else -> settingsContent(
                                            { navigateTo(AppDestination.PROFILE) },
                                            { navigateTo(AppDestination.DASHBOARD) }
                                        )
                                    }
                                } else if (signedIn) privateContent {
                                    if (destination !in allowedDestinations) {
                                        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                                            DornaAccessState()
                                            TextButton(onClick = { navigateTo(AppDestination.DASHBOARD) }) {
                                                Text(stringResource(R.string.action_home))
                                            }
                                        }
                                    } else when (destination) {
                                        AppDestination.DASHBOARD -> if (dashboardContent != null) dashboardContent(navigateTo,
                                            ModuleNavigation.shortcuts(allowedDestinations).filter { it != AppDestination.DASHBOARD },
                                            openDashboardTarget)
                                        else DashboardScreen(onOpenModule = navigateTo,
                                            companyName = companyName,
                                            destinations = ModuleNavigation.shortcuts(allowedDestinations)
                                                .filter { it != AppDestination.DASHBOARD })
                                        AppDestination.MORE -> ModuleMenuScreen(
                                            allowed = allowedDestinations,
                                            onNavigate = navigateTo,
                                            onLogout = onLogout,
                                            userName = userName,
                                            userRole = userRole,
                                            permittedCompanies = permittedCompanies,
                                            companyName = companyName
                                        )
                                        AppDestination.FACTURAS -> if (invoicesContent != null) invoicesContent(
                                            { navigateTo(AppDestination.DASHBOARD) }, returnFromExternalInvoice)
                                        else com.example.grupodorna.ui.invoices.InvoicesScreen(
                                            companyName = companyName, onHome = { navigateTo(AppDestination.DASHBOARD) })
                                        AppDestination.ALBARANES -> if (deliveryContent != null) deliveryContent(
                                            { navigateTo(AppDestination.DASHBOARD) }, openInvoice)
                                        else com.example.grupodorna.ui.deliverynotes.DeliveryNotesScreen(
                                            companyName = companyName, onHome = { navigateTo(AppDestination.DASHBOARD) })
                                        AppDestination.PEDIDOS -> if (ordersContent != null) ordersContent { navigateTo(AppDestination.DASHBOARD) }
                                        else com.example.grupodorna.ui.orders.OrdersScreen(
                                            companyName = companyName, onHome = { navigateTo(AppDestination.DASHBOARD) })
                                        AppDestination.PRESUPUESTOS -> if (quotesContent != null) quotesContent { navigateTo(AppDestination.DASHBOARD) }
                                        else com.example.grupodorna.ui.quotes.QuotesScreen(
                                            companyName = companyName, onHome = { navigateTo(AppDestination.DASHBOARD) })
                                        AppDestination.OBRAS -> if (worksContent != null) worksContent(
                                            { navigateTo(AppDestination.DASHBOARD) }, openWorkQuote, openWorkDocuments)
                                        else com.example.grupodorna.ui.works.WorksScreen(
                                            companyName = companyName, onHome = { navigateTo(AppDestination.DASHBOARD) })
                                        AppDestination.PROVEEDORES -> if (suppliersContent != null) suppliersContent { navigateTo(AppDestination.DASHBOARD) }
                                        else com.example.grupodorna.ui.suppliers.SuppliersScreen(
                                            companyName = companyName, onHome = { navigateTo(AppDestination.DASHBOARD) })
                                        AppDestination.CLIENTES -> if (clientsContent != null) clientsContent { navigateTo(AppDestination.DASHBOARD) }
                                        else com.example.grupodorna.ui.clients.ClientsScreen(
                                            companyName = companyName,
                                            onHome = { navigateTo(AppDestination.DASHBOARD) })
                                        AppDestination.EMPLEADOS -> if (employeesContent != null) employeesContent { navigateTo(AppDestination.DASHBOARD) }
                                        else com.example.grupodorna.ui.employees.EmployeesScreen(
                                            companyName, onHome = { navigateTo(AppDestination.DASHBOARD) })
                                        AppDestination.VEHICULOS -> if (vehiclesContent != null) vehiclesContent { navigateTo(AppDestination.DASHBOARD) }
                                        else com.example.grupodorna.ui.vehicles.VehiclesScreen(
                                            companyName = companyName, onHome = { navigateTo(AppDestination.DASHBOARD) })
                                        AppDestination.AUSENCIAS -> if (absencesContent != null) absencesContent { navigateTo(AppDestination.DASHBOARD) }
                                        else com.example.grupodorna.ui.absences.AbsencesScreen(
                                            companyName, onHome = { navigateTo(AppDestination.DASHBOARD) })
                                        AppDestination.DOCUMENTOS -> if (documentsContent != null) documentsContent { navigateTo(AppDestination.DASHBOARD) }
                                        else com.example.grupodorna.ui.documents.DocumentsScreen(
                                            companyName, onHome = { navigateTo(AppDestination.DASHBOARD) })
                                        AppDestination.INFORMES -> if (reportsContent != null) reportsContent({ navigateTo(AppDestination.DASHBOARD) }, { source ->
                                            navigateTo(when(source) {
                                                com.example.grupodorna.domain.model.ReportRelatedSource.DUES -> AppDestination.VENCIMIENTOS
                                                com.example.grupodorna.domain.model.ReportRelatedSource.WORKS -> AppDestination.OBRAS
                                                com.example.grupodorna.domain.model.ReportRelatedSource.QUOTES -> AppDestination.PRESUPUESTOS
                                            })
                                        }, openReportTarget) else com.example.grupodorna.ui.reports.ReportsScreen(
                                            onHome = { navigateTo(AppDestination.DASHBOARD) })
                                        AppDestination.COBROS, AppDestination.PAGOS, AppDestination.VENCIMIENTOS -> {
                                            val section = when (destination) {
                                                AppDestination.COBROS -> com.example.grupodorna.domain.model.TreasurySection.COLLECTIONS
                                                AppDestination.PAGOS -> com.example.grupodorna.domain.model.TreasurySection.PAYMENTS
                                                else -> com.example.grupodorna.domain.model.TreasurySection.DUES
                                            }
                                            if (treasuryContent != null) treasuryContent(section,
                                                { navigateTo(AppDestination.DASHBOARD) }, openInvoice)
                                            else com.example.grupodorna.ui.treasury.TreasuryScreen(companyName, onHome = { navigateTo(AppDestination.DASHBOARD) })
                                        }
                                        AppDestination.TESORERIA -> if (forecastContent != null) forecastContent(
                                            { navigateTo(AppDestination.DASHBOARD) }, openInvoice)
                                        else com.example.grupodorna.ui.treasury.TreasuryForecastScreen(null, companyName,
                                            onHome = { navigateTo(AppDestination.DASHBOARD) })
                                        else -> ModulePlaceholderScreen(destination, onHome = { navigateTo(AppDestination.DASHBOARD) })
                                    }
                                } else DornaLoadingState()
                            }
                        }
                    }
                    }
                        LaunchedEffect(sessionState, current) {
                            val target = when (sessionState) {
                                SessionState.CHECKING -> AppDestination.SPLASH
                                SessionState.SIGNED_OUT -> AppDestination.LOGIN
                                SessionState.SIGNED_IN -> AppDestination.DASHBOARD
                            }
                            val route = navController.currentDestination?.route
                            val alreadyInPrivateArea = signedIn && AppDestination.modules.any { it.route == route }
                            if (route != target.route && !alreadyInPrivateArea) {
                                navController.navigate(target.route) {
                                    popUpTo(navController.graph.id) { inclusive = true }
                                    launchSingleTop = true
                                }
                            }
                        }
                }
            }
        }
    }
    BackHandler(enabled = signedIn && current in AppDestination.modules) {
        if (!consumeDetailBack()) navigateTo(AppDestination.DASHBOARD)
    }
}

// One home entry and at most one secondary entry; access is checked at navigation and rendering.
internal fun NavHostController.openMainDestination(
    destination: AppDestination,
    allowed: Set<AppDestination> = ModuleNavigation.contextDestinations
) {
    if (destination !in allowed || destination == AppDestination.LOGIN || destination == AppDestination.SPLASH ||
        currentDestination?.route == destination.route) return
    val hasHome = runCatching { getBackStackEntry(AppDestination.DASHBOARD.route) }.isSuccess
    navigate(destination.route) {
        if (hasHome) popUpTo(AppDestination.DASHBOARD.route) { inclusive = false }
        else popUpTo(graph.id) { inclusive = true }
        launchSingleTop = true
    }
}
