package com.example.grupodorna.ui

import android.content.res.Configuration
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.grupodorna.core.ui.theme.GrupoDornaTheme
import com.example.grupodorna.domain.model.SessionState
import com.example.grupodorna.domain.model.AuthFailure
import com.example.grupodorna.domain.model.ThemeMode
import com.example.grupodorna.domain.model.ReportDocumentSource
import com.example.grupodorna.domain.model.ReportDrilldown
import com.example.grupodorna.navigation.AppNavigationViewModel
import com.example.grupodorna.navigation.DornaNavigation
import com.example.grupodorna.navigation.ModuleNavigation
import com.example.grupodorna.ui.auth.AuthUiState
import com.example.grupodorna.ui.auth.LoginRoute
import com.example.grupodorna.ui.auth.LoginScreen
import com.example.grupodorna.ui.session.CompanySessionScreen
import com.example.grupodorna.ui.session.CompanySessionViewModel
import com.example.grupodorna.ui.session.CompanySessionUiState
import com.example.grupodorna.ui.profile.UserProfileScreen
import com.example.grupodorna.ui.dashboard.DashboardRoute
import com.example.grupodorna.ui.dashboard.DashboardViewModel
import com.example.grupodorna.ui.clients.ClientsViewModel
import com.example.grupodorna.ui.clients.ClientsRoute
import com.example.grupodorna.ui.suppliers.SuppliersViewModel
import com.example.grupodorna.ui.suppliers.SuppliersRoute
import com.example.grupodorna.ui.works.WorksViewModel
import com.example.grupodorna.ui.works.WorksRoute
import com.example.grupodorna.ui.quotes.QuotesViewModel
import com.example.grupodorna.ui.quotes.QuotesRoute
import com.example.grupodorna.ui.orders.OrdersViewModel
import com.example.grupodorna.ui.orders.OrdersRoute
import com.example.grupodorna.ui.deliverynotes.DeliveryViewModel
import com.example.grupodorna.ui.deliverynotes.DeliveryRoute
import com.example.grupodorna.ui.invoices.InvoiceViewModel
import com.example.grupodorna.ui.invoices.InvoiceRoute
import com.example.grupodorna.ui.treasury.TreasuryViewModel
import com.example.grupodorna.ui.treasury.TreasuryRoute
import com.example.grupodorna.ui.treasury.TreasuryForecastRoute
import com.example.grupodorna.ui.treasury.TreasuryForecastViewModel
import com.example.grupodorna.ui.employees.EmployeesViewModel
import com.example.grupodorna.ui.employees.EmployeesRoute
import com.example.grupodorna.ui.vehicles.VehiclesViewModel
import com.example.grupodorna.ui.vehicles.VehiclesRoute
import com.example.grupodorna.ui.absences.AbsencesViewModel
import com.example.grupodorna.ui.absences.AbsencesRoute
import com.example.grupodorna.ui.documents.DocumentsViewModel
import com.example.grupodorna.ui.documents.DocumentsRoute
import com.example.grupodorna.ui.reports.ReportsViewModel
import com.example.grupodorna.ui.reports.ReportsRoute
import com.example.grupodorna.ui.connectivity.ConnectivityViewModel
import com.example.grupodorna.ui.connectivity.ConnectivityBanner
import com.example.grupodorna.ui.settings.SettingsScreen
import com.example.grupodorna.ui.settings.ThemeViewModel
import com.example.grupodorna.domain.repository.ConnectivityStatus

@Composable
fun DornaApp(viewModel: AppNavigationViewModel = hiltViewModel(), companyViewModel: CompanySessionViewModel = hiltViewModel(),
    dashboardViewModel: DashboardViewModel = hiltViewModel(), clientsViewModel: ClientsViewModel = hiltViewModel(),
    suppliersViewModel: SuppliersViewModel = hiltViewModel(), worksViewModel: WorksViewModel = hiltViewModel(),
    quotesViewModel: QuotesViewModel = hiltViewModel(), ordersViewModel: OrdersViewModel = hiltViewModel(), deliveryViewModel: DeliveryViewModel = hiltViewModel(),
    invoiceViewModel: InvoiceViewModel = hiltViewModel(), treasuryViewModel: TreasuryViewModel = hiltViewModel(),
    treasuryForecastViewModel: TreasuryForecastViewModel = hiltViewModel(),
    employeesViewModel: EmployeesViewModel = hiltViewModel(), absencesViewModel: AbsencesViewModel = hiltViewModel(),
    vehiclesViewModel: VehiclesViewModel = hiltViewModel(),
    documentsViewModel: DocumentsViewModel = hiltViewModel(), reportsViewModel: ReportsViewModel = hiltViewModel(),
    connectivityViewModel: ConnectivityViewModel = hiltViewModel(),
    themeViewModel: ThemeViewModel = hiltViewModel()) {
    val connectivityStatus by connectivityViewModel.status.collectAsStateWithLifecycle()
    val validatedDismissed by connectivityViewModel.validatedDismissed.collectAsStateWithLifecycle()
    val sessionState by viewModel.sessionState.collectAsStateWithLifecycle()
    val sessionFailure by viewModel.sessionFailure.collectAsStateWithLifecycle()
    val companyState by companyViewModel.uiState.collectAsStateWithLifecycle()
    val themeMode by themeViewModel.mode.collectAsStateWithLifecycle()

    LaunchedEffect(sessionState) {
        if (sessionState != SessionState.SIGNED_IN) {
            connectivityViewModel.resetSession()
        }
    }

    DornaAppContent(sessionState, sessionFailure, companyState, viewModel::logout,
        companyViewModel::selectCompany, companyViewModel::changeCompany, companyViewModel::reload,
        dashboardViewModel = dashboardViewModel,
        clientsViewModel = clientsViewModel,
        suppliersViewModel = suppliersViewModel,
        worksViewModel = worksViewModel,
        quotesViewModel = quotesViewModel,
        ordersViewModel = ordersViewModel,
        deliveryViewModel = deliveryViewModel,
        invoiceViewModel = invoiceViewModel,
        treasuryViewModel = treasuryViewModel,
        treasuryForecastViewModel = treasuryForecastViewModel,
        employeesViewModel = employeesViewModel,
        vehiclesViewModel = vehiclesViewModel,
        absencesViewModel = absencesViewModel,
        documentsViewModel = documentsViewModel,
        reportsViewModel = reportsViewModel,
        connectivityStatus = connectivityStatus,
        validatedDismissed = validatedDismissed,
        onDismissValidated = connectivityViewModel::dismissValidated,
        themeMode = themeMode,
        onThemeModeChange = themeViewModel::setMode,
        loginContent = { LoginRoute() })
}

// The same production container can be verified with presentation states, without Hilt or a backend.
@Composable
internal fun DornaAppContent(
    sessionState: SessionState,
    sessionFailure: AuthFailure?,
    companyState: CompanySessionUiState,
    onLogout: () -> Unit,
    onSelectCompany: (Long) -> Unit,
    onChangeCompany: () -> Unit,
    onReload: () -> Unit,
    darkTheme: Boolean = isSystemInDarkTheme(),
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    onThemeModeChange: (ThemeMode) -> Unit = {},
    dashboardViewModel: DashboardViewModel? = null,
    clientsViewModel: ClientsViewModel? = null,
    suppliersViewModel: SuppliersViewModel? = null,
    worksViewModel: WorksViewModel? = null,
    quotesViewModel: QuotesViewModel? = null,
    ordersViewModel: OrdersViewModel? = null,
    deliveryViewModel: DeliveryViewModel? = null,
    invoiceViewModel: InvoiceViewModel? = null,
    treasuryViewModel: TreasuryViewModel? = null,
    treasuryForecastViewModel: TreasuryForecastViewModel? = null,
    employeesViewModel: EmployeesViewModel? = null,
    vehiclesViewModel: VehiclesViewModel? = null,
    absencesViewModel: AbsencesViewModel? = null,
    documentsViewModel: DocumentsViewModel? = null,
    reportsViewModel: ReportsViewModel? = null,
    connectivityStatus: ConnectivityStatus? = null,
    validatedDismissed: Boolean = false,
    onDismissValidated: () -> Unit = {},
    loginContent: @Composable () -> Unit
) {
    val resolvedDarkTheme = themeMode.isDark(darkTheme)
    var localValidatedDismissed by rememberSaveable { mutableStateOf(false) }
    var pendingReportTarget by remember { mutableStateOf<ReportDrilldown?>(null) }
    var reportReturnTarget by remember { mutableStateOf<ReportDrilldown?>(null) }
    LaunchedEffect(sessionState) {
        if (sessionState != SessionState.SIGNED_IN) {
            localValidatedDismissed = false
            pendingReportTarget = null
            reportReturnTarget = null
        }
    }
    if (dashboardViewModel != null) LaunchedEffect(sessionState, companyState.session) {
        dashboardViewModel.setContext(companyState.session, sessionState == SessionState.SIGNED_IN)
    }
    if (clientsViewModel != null) LaunchedEffect(sessionState, companyState.session) {
        clientsViewModel.setContext(companyState.session, sessionState == SessionState.SIGNED_IN)
    }
    if (suppliersViewModel != null) LaunchedEffect(sessionState, companyState.session) {
        suppliersViewModel.setContext(companyState.session, sessionState == SessionState.SIGNED_IN)
    }
    if (worksViewModel != null) LaunchedEffect(sessionState, companyState.session) {
        worksViewModel.setContext(companyState.session, sessionState == SessionState.SIGNED_IN)
    }
    if (quotesViewModel != null) LaunchedEffect(sessionState, companyState.session) {
        quotesViewModel.setContext(companyState.session, sessionState == SessionState.SIGNED_IN)
    }
    if (ordersViewModel != null) LaunchedEffect(sessionState, companyState.session) {
        ordersViewModel.setContext(companyState.session, sessionState == SessionState.SIGNED_IN)
    }
    if (deliveryViewModel != null) LaunchedEffect(sessionState, companyState.session) {
        deliveryViewModel.setContext(companyState.session, sessionState == SessionState.SIGNED_IN)
    }
    if (invoiceViewModel != null) LaunchedEffect(sessionState, companyState.session) {
        invoiceViewModel.setContext(companyState.session, sessionState == SessionState.SIGNED_IN)
    }
    if (treasuryViewModel != null) LaunchedEffect(sessionState, companyState.session) {
        treasuryViewModel.setContext(companyState.session, sessionState == SessionState.SIGNED_IN)
    }
    if (treasuryForecastViewModel != null) LaunchedEffect(sessionState, companyState.session) {
        treasuryForecastViewModel.setContext(companyState.session, sessionState == SessionState.SIGNED_IN)
    }
    if (employeesViewModel != null) LaunchedEffect(sessionState, companyState.session) {
        employeesViewModel.setContext(companyState.session, sessionState == SessionState.SIGNED_IN)
    }
    if (vehiclesViewModel != null) LaunchedEffect(sessionState, companyState.session) {
        vehiclesViewModel.setContext(companyState.session, sessionState == SessionState.SIGNED_IN)
    }
    if (absencesViewModel != null) LaunchedEffect(sessionState, companyState.session) {
        absencesViewModel.setContext(companyState.session, sessionState == SessionState.SIGNED_IN)
    }
    if (documentsViewModel != null) LaunchedEffect(sessionState, companyState.session) {
        documentsViewModel.setContext(companyState.session, sessionState == SessionState.SIGNED_IN)
    }
    if (reportsViewModel != null) LaunchedEffect(sessionState, companyState.session) {
        reportsViewModel.setContext(companyState.session, sessionState == SessionState.SIGNED_IN)
    }
    GrupoDornaTheme(resolvedDarkTheme) {
        // Dispose screens and their remembered navigation history at company/user boundaries.
        key(companyState.directory?.user?.id ?: companyState.session?.user?.id, companyState.session?.company?.id) {
        val effectiveValidatedDismissed = validatedDismissed || localValidatedDismissed
        DornaNavigation(sessionState, loginContent = loginContent,
            connectivityContent = {
                connectivityStatus?.let {
                    ConnectivityBanner(
                        status = it,
                        validatedDismissed = effectiveValidatedDismissed,
                        onDismissValidated = {
                            localValidatedDismissed = true
                            onDismissValidated()
                        }
                    )
                }
            },
            onLogout = onLogout, sessionFailure = sessionFailure,
            isContextReady = companyState.session != null,
            companyName = companyState.session?.company?.name,
            userName = companyState.session?.user?.username ?: companyState.directory?.user?.username,
            userRole = companyState.directory?.roles?.firstOrNull()?.name,
            permittedCompanies = companyState.directory?.companies ?: companyState.session?.company?.let { listOf(it) } ?: emptyList(),
            canChangeCompany = (companyState.directory?.companies?.size ?: 0) > 1,
            onChangeCompany = onChangeCompany,
            isDarkTheme = resolvedDarkTheme,
            onToggleTheme = {
                onThemeModeChange(if (resolvedDarkTheme) ThemeMode.LIGHT else ThemeMode.DARK)
            },
            allowedDestinations = ModuleNavigation.allowedDestinations(companyState.session, sessionState == SessionState.SIGNED_IN),
            documentsContent = if (documentsViewModel == null) null else { home -> DocumentsRoute(documentsViewModel, sessionState, companyState.session, home) },
            hasExternalWorkDocuments = { documentsViewModel?.isExternalWork() == true },
            prepareWorkDocuments = { work -> documentsViewModel?.openWork(
                companyState.session, sessionState == SessionState.SIGNED_IN, work) == true },
            onDocumentsBack = { documentsViewModel?.back() ?: false },
            reportsContent = if (reportsViewModel == null) null else { home, related, drilldown ->
                ReportsRoute(reportsViewModel, sessionState, companyState.session, home, related, drilldown)
            },
            dashboardContent = if (dashboardViewModel == null) null else { navigate, destinations, metric ->
                DashboardRoute(dashboardViewModel, sessionState, companyState.session, navigate, destinations, metric)
            },
            clientsContent = if (clientsViewModel == null) null else { home ->
                ClientsRoute(clientsViewModel, sessionState, companyState.session, home)
            },
            onClientsBack = { clientsViewModel?.back() ?: false },
            suppliersContent = if (suppliersViewModel == null) null else { home ->
                SuppliersRoute(suppliersViewModel, sessionState, companyState.session, home)
            },
            onSuppliersBack = { suppliersViewModel?.back() ?: false },
            worksContent = if (worksViewModel == null) null else { home, openQuote, openDocuments ->
                WorksRoute(worksViewModel, sessionState, companyState.session, home, openQuote, openDocuments,
                    connectivityStatus = connectivityStatus ?: ConnectivityStatus.UNKNOWN)
            },
            onWorksBack = { worksViewModel?.back() ?: false },
            quotesContent = if (quotesViewModel == null) null else { home ->
                QuotesRoute(quotesViewModel, sessionState, companyState.session, home)
            },
            onQuotesBack = { quotesViewModel?.back() ?: false },
            hasExternalWorkQuote = { quotesViewModel?.isExternalWorkQuote() == true },
            prepareWorkQuote = { work, quote -> quotesViewModel?.openWorkQuote(work, quote) == true },
            ordersContent = if (ordersViewModel == null) null else { home ->
                OrdersRoute(ordersViewModel, sessionState, companyState.session, home)
            },
            onOrdersBack = { ordersViewModel?.back() ?: false },
            deliveryContent = if (deliveryViewModel == null) null else { home, openInvoice ->
                DeliveryRoute(deliveryViewModel, sessionState, companyState.session, home, openInvoice)
            },
            onDeliveryBack = { deliveryViewModel?.back() ?: false },
            invoicesContent = if (invoiceViewModel == null) null else { home, externalBack ->
                InvoiceRoute(invoiceViewModel, sessionState, companyState.session, home, externalBack)
            },
            onInvoicesBack = { invoiceViewModel?.back() ?: false },
            hasExternalInvoice = { invoiceViewModel?.shouldReturnToOrigin() == true },
            prepareInvoice = { type, id -> invoiceViewModel?.openExternal(type, id) == true },
            currentCompanyId = companyState.session?.company?.id,
            onSelectReportCompany = onSelectCompany,
            prepareReportDrilldown = { target ->
                val selected=companyState.session?.takeIf { it.company.id==target.companyId }
                if(selected==null) false else {
                    invoiceViewModel?.setContext(selected,sessionState==SessionState.SIGNED_IN)
                    treasuryViewModel?.setContext(selected,sessionState==SessionState.SIGNED_IN)
                    when(target.source) {
                        ReportDocumentSource.CLIENT_INVOICES,ReportDocumentSource.SUPPLIER_INVOICES,
                        ReportDocumentSource.CLIENT_BALANCES,ReportDocumentSource.SUPPLIER_BALANCES ->
                            invoiceViewModel?.openReport(target)==true
                        ReportDocumentSource.COLLECTIONS,ReportDocumentSource.PAYMENTS ->
                            treasuryViewModel?.openReport(target)==true
                    }
                }
            },
            restoreReport = { target ->
                companyState.session?.let { selected ->
                    reportsViewModel?.setContext(selected,sessionState==SessionState.SIGNED_IN)
                    reportsViewModel?.restore(target)
                }
            },
            pendingReportTarget = pendingReportTarget,
            reportReturnTarget = reportReturnTarget,
            onQueueReportTarget = { target, needsCompanyChange ->
                reportReturnTarget=target
                pendingReportTarget=target.takeIf { needsCompanyChange }
            },
            onReportTargetPrepared = { pendingReportTarget=null },
            onReportReturnConsumed = { pendingReportTarget=null; reportReturnTarget=null },
            employeesContent = if (employeesViewModel == null) null else { home -> EmployeesRoute(employeesViewModel, sessionState, companyState.session, home) },
            onEmployeesBack = { employeesViewModel?.back() ?: false },
            vehiclesContent = if (vehiclesViewModel == null) null else { home -> VehiclesRoute(vehiclesViewModel, sessionState, companyState.session, home) },
            absencesContent = if (absencesViewModel == null) null else { home -> AbsencesRoute(absencesViewModel, sessionState, companyState.session, home) },
            onAbsencesBack = { absencesViewModel?.back() ?: false },
            treasuryContent = if (treasuryViewModel == null) null else { section, home, openInvoice ->
                TreasuryRoute(treasuryViewModel, section, sessionState, companyState.session, home, openInvoice)
            },
            forecastContent = if (treasuryForecastViewModel == null) null else { home, openInvoice ->
                TreasuryForecastRoute(treasuryForecastViewModel, sessionState, companyState.session, home, openInvoice)
            },
            onTreasuryBack = { treasuryViewModel?.back() ?: false },
            hasExternalTreasury = { treasuryViewModel?.uiState?.value?.reportTarget == true },
            profileContent = { settings ->
                UserProfileScreen(companyState, settings, onReload, onLogout)
            },
            settingsContent = { profile, home ->
                SettingsScreen(themeMode, onThemeModeChange, profile, home)
            },
            privateContent = { content ->
                CompanySessionScreen(companyState, onSelectCompany,
                    onChangeCompany, onReload,
                    showContextHeader = false, content = content)
            })
        }
    }
}

@Preview(name = "Login", widthDp = 360, heightDp = 800, showBackground = true)
@Preview(name = "Login oscuro", widthDp = 360, heightDp = 800,
    uiMode = Configuration.UI_MODE_NIGHT_YES, showBackground = true)
@Composable
private fun LoginPreview() {
    GrupoDornaTheme {
        DornaNavigation(SessionState.SIGNED_OUT, loginContent = {
            LoginScreen(AuthUiState(), onUsernameChange = {}, onSubmit = {})
        })
    }
}

@Preview(name = "Navegación tablet", widthDp = 1000, heightDp = 800, showBackground = true)
@Composable
private fun NavigationPreview() {
    GrupoDornaTheme {
        DornaNavigation(SessionState.SIGNED_IN, loginContent = {
            LoginScreen(AuthUiState(), onUsernameChange = {}, onSubmit = {})
        })
    }
}
