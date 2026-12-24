package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.ui.BillCollectViewModel
import com.example.ui.components.NavyGradientHeader
import com.example.ui.navigation.BillCollectBottomBar
import com.example.ui.navigation.BillCollectDrawerContent
import com.example.ui.navigation.Routes
import com.example.ui.screens.AllBillsScreen
import com.example.ui.screens.BillDetailsScreen
import com.example.ui.screens.CustomerHistoryScreen
import com.example.ui.screens.DailyReportScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.EditDeleteHistoryScreen
import com.example.ui.screens.ExpensesScreen
import com.example.ui.screens.LockScreen
import com.example.ui.screens.LoginScreen
import com.example.ui.screens.MonthlyReportScreen
import com.example.ui.screens.NewBillScreen
import com.example.ui.screens.OfficeHandoverScreen
import com.example.ui.screens.PdfReportsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.YearlyHistoryScreen
import com.example.ui.theme.BackgroundIce
import com.example.ui.theme.BillCollectTheme
import com.example.util.LocalStrings
import com.example.util.stringsFor
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val viewModel: BillCollectViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val prefs by viewModel.prefs.collectAsStateWithLifecycle()
            val strings = remember(prefs.languageCode) { stringsFor(prefs.languageCode) }

            CompositionLocalProvider(LocalStrings provides strings) {
                BillCollectTheme {
                    // Periodic auto-lock checker while app is open
                    LaunchedEffect(prefs.isLoggedIn, prefs.isLocked, prefs.autoLockSeconds) {
                        if (prefs.isLoggedIn && !prefs.isLocked && prefs.autoLockSeconds > 0) {
                            while (true) {
                                delay(5_000L)
                                viewModel.checkAutoLock()
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(Unit) {
                                awaitPointerEventScope {
                                    while (true) {
                                        awaitPointerEvent()
                                        viewModel.recordUserActivity()
                                    }
                                }
                            }
                    ) {
                        when {
                            !prefs.isLoggedIn -> {
                                LoginScreen(
                                    isDefaultCredentials = prefs.isDefaultCredentials,
                                    initialUsername = prefs.savedUsername,
                                    initialPassword = prefs.savedPassword,
                                    initialRemember = prefs.rememberCredentials,
                                    hasPatternLock = prefs.hasPatternLock,
                                    showPatternPath = prefs.showPatternPath,
                                    onToggleLanguage = { viewModel.toggleLanguage() },
                                    onLogin = { u, p, remember -> viewModel.login(u, p, remember) },
                                    onLoginWithPattern = { pattern -> viewModel.loginWithPattern(pattern) },
                                    onSetupPatternWithPassword = { pwd, pattern ->
                                        viewModel.updatePatternWithPassword(pwd, pattern)
                                    }
                                )
                            }
                            prefs.isLocked -> {
                                LockScreen(
                                    hasPatternLock = prefs.hasPatternLock,
                                    showPatternPath = prefs.showPatternPath,
                                    onUnlockWithPin = { pin -> viewModel.unlockWithPin(pin) },
                                    onUnlockWithPassword = { pwd -> viewModel.unlockWithPassword(pwd) },
                                    onUnlockWithPattern = { pattern -> viewModel.unlockWithPattern(pattern) },
                                    onLogout = { viewModel.logout() }
                                )
                            }
                            else -> {
                                MainAppShell(viewModel = viewModel)
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.checkAutoLock()
    }

    override fun onPause() {
        super.onPause()
        viewModel.recordUserActivity()
    }
}

@androidx.compose.runtime.Composable
private fun MainAppShell(viewModel: BillCollectViewModel) {
    val strings = LocalStrings.current
    val navController = rememberNavController()
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: Routes.DASHBOARD

    val prefs by viewModel.prefs.collectAsStateWithLifecycle()
    val metrics by viewModel.dashboardMetrics.collectAsStateWithLifecycle()
    val customers by viewModel.customers.collectAsStateWithLifecycle()
    val bills by viewModel.bills.collectAsStateWithLifecycle()
    val handoverAudits by viewModel.handoverAudits.collectAsStateWithLifecycle()
    val auditLogs by viewModel.auditLogs.collectAsStateWithLifecycle()
    val expenses by viewModel.expenses.collectAsStateWithLifecycle()
    val schedules by viewModel.notificationSchedules.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()

    LaunchedEffect(message) {
        val m = message
        if (m != null) {
            snackbarHostState.showSnackbar(m)
            viewModel.clearMessage()
        }
    }

    fun navigateTo(route: String) {
        scope.launch { drawerState.close() }
        if (currentRoute == route) return
        navController.navigate(route) {
            popUpTo(Routes.DASHBOARD) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    val isSubScreen = currentRoute.startsWith("bill_details") || currentRoute == Routes.EDIT_DELETE_HISTORY
    val headerTitle = when {
        currentRoute == Routes.DASHBOARD -> strings.appName
        currentRoute == Routes.NEW_BILL -> strings.navNewBill
        currentRoute == Routes.ALL_BILLS -> strings.navAllBills
        currentRoute.startsWith("bill_details") -> strings.billDetails
        currentRoute == Routes.DAILY_REPORT -> strings.navDailyReport
        currentRoute == Routes.MONTHLY_REPORT -> strings.navMonthlyReport
        currentRoute == Routes.CUSTOMER_HISTORY -> strings.navCustomerHistory
        currentRoute == Routes.YEARLY_HISTORY -> strings.navYearlyHistory
        currentRoute == Routes.OFFICE_HANDOVER -> strings.navOfficeHandover
        currentRoute == Routes.PDF_REPORTS -> strings.navPdfReports
        currentRoute == Routes.EXPENSES -> strings.navExpenses
        currentRoute == Routes.SETTINGS -> strings.navSettings
        currentRoute == Routes.EDIT_DELETE_HISTORY -> strings.navEditDeleteHistory
        else -> strings.appName
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = !isSubScreen,
        drawerContent = {
            BillCollectDrawerContent(
                currentRoute = currentRoute,
                onNavigate = { route -> navigateTo(route) }
            )
        }
    ) {
        Scaffold(
            containerColor = BackgroundIce,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                NavyGradientHeader(
                    title = headerTitle,
                    showBack = isSubScreen,
                    onMenuClick = { scope.launch { drawerState.open() } },
                    onBackClick = { navController.popBackStack() },
                    showLanguageSwitch = true,
                    onToggleLanguage = { viewModel.toggleLanguage() },
                    showLockButton = true,
                    onLockClick = { viewModel.lockNow() }
                )
            },
            bottomBar = {
                if (!isSubScreen) {
                    BillCollectBottomBar(
                        currentRoute = currentRoute,
                        onNavigate = { route -> navigateTo(route) }
                    )
                }
            }
        ) { innerPadding ->
            NavHost(
                navController = navController,
                startDestination = Routes.DASHBOARD,
                modifier = Modifier.padding(innerPadding)
            ) {
                composable(Routes.DASHBOARD) {
                    DashboardScreen(
                        metrics = metrics,
                        onNewBillClick = { navigateTo(Routes.NEW_BILL) },
                        onOfficeHandoverClick = { navigateTo(Routes.OFFICE_HANDOVER) },
                        onAddExpenseClick = { navigateTo(Routes.EXPENSES) }
                    )
                }
                composable(Routes.NEW_BILL) {
                    NewBillScreen(
                        customers = customers,
                        onLookupCustomer = { id -> viewModel.lookupCustomer(id) },
                        onCollectBill = { id, name, addr, amt, date, override, isPaymentGiven ->
                            viewModel.collectBill(id, name, addr, amt, date, override, isPaymentGiven)
                        },
                        onShowMessage = { viewModel.showMessage(it) }
                    )
                }
                composable(Routes.ALL_BILLS) {
                    AllBillsScreen(
                        bills = bills,
                        onBillClick = { billId -> navController.navigate(Routes.billDetails(billId)) }
                    )
                }
                composable(
                    route = Routes.BILL_DETAILS,
                    arguments = listOf(navArgument("billId") { type = NavType.LongType })
                ) { entry ->
                    val billId = entry.arguments?.getLong("billId") ?: 0L
                    BillDetailsScreen(
                        billId = billId,
                        onLoadBill = { viewModel.getBillById(it) },
                        onToggleHandover = { b, checked -> viewModel.toggleHandover(b, checked) },
                        onUpdateBill = { id, name, area, amt, date ->
                            viewModel.updateBill(id, name, area, amt, date)
                        },
                        onDeleteBill = { id -> viewModel.deleteBill(id) },
                        onDeletedBack = { navController.popBackStack() },
                        onShowMessage = { viewModel.showMessage(it) }
                    )
                }
                composable(Routes.OFFICE_HANDOVER) {
                    OfficeHandoverScreen(
                        allBills = bills,
                        handoverAudits = handoverAudits,
                        onToggleHandover = { b, checked -> viewModel.toggleHandover(b, checked) }
                    )
                }
                composable(Routes.DAILY_REPORT) {
                    DailyReportScreen(bills = bills, expenses = expenses)
                }
                composable(Routes.MONTHLY_REPORT) {
                    MonthlyReportScreen(bills = bills, expenses = expenses)
                }
                composable(Routes.YEARLY_HISTORY) {
                    YearlyHistoryScreen(bills = bills, expenses = expenses)
                }
                composable(Routes.CUSTOMER_HISTORY) {
                    CustomerHistoryScreen(
                        customers = customers,
                        bills = bills,
                        schedules = schedules,
                        onAddCustomer = { id, name, addr, amt ->
                            viewModel.saveNewCustomer(id, name, addr, amt)
                        },
                        onUpdateCustomer = { id, name, addr, amt ->
                            viewModel.updateCustomer(id, name, addr, amt)
                        },
                        onDeleteCustomer = { id -> viewModel.deleteCustomer(id) },
                        onShowMessage = { viewModel.showMessage(it) }
                    )
                }
                composable(Routes.PDF_REPORTS) {
                    PdfReportsScreen(
                        bills = bills,
                        username = prefs.username,
                        onSavePdf = { report, uri -> viewModel.savePdf(report, uri) },
                        onSharePdf = { report -> viewModel.sharePdf(report) },
                        onPrintPdf = { report -> viewModel.printPdf(report) },
                        onShowMessage = { viewModel.showMessage(it) }
                    )
                }
                composable(Routes.EXPENSES) {
                    ExpensesScreen(
                        expenses = expenses,
                        onAddExpense = { date, cat, desc, amt ->
                            viewModel.addExpense(date, cat, desc, amt)
                        },
                        onUpdateExpense = { id, date, cat, desc, amt ->
                            viewModel.updateExpense(id, date, cat, desc, amt)
                        },
                        onDeleteExpense = { id -> viewModel.deleteExpense(id) },
                        onShowMessage = { viewModel.showMessage(it) }
                    )
                }
                composable(Routes.SETTINGS) {
                    SettingsScreen(
                        prefs = prefs,
                        onSetLanguage = { viewModel.setLanguage(it) },
                        onChangePassword = { cur, user, newPwd ->
                            viewModel.changePassword(cur, user, newPwd)
                        },
                        onChangePin = { cur, newPin -> viewModel.changePin(cur, newPin) },
                        onUpdatePattern = { curPwd, pattern -> viewModel.updatePatternWithPassword(curPwd, pattern) },
                        onSetPatternEnabled = { viewModel.setPatternEnabled(it) },
                        onSetShowPatternPath = { viewModel.setShowPatternPath(it) },
                        onClearPattern = { curPwd -> viewModel.clearPatternWithPassword(curPwd) },
                        onSetAutoLockSeconds = { viewModel.setAutoLockSeconds(it) },
                        onUpdateNotificationSettings = { enabled, h, m ->
                            viewModel.updateNotificationSettings(enabled, h, m)
                        },
                        onSendTestNotification = { viewModel.sendTestNotification() },
                        onRescheduleReminders = { viewModel.rescheduleReminders(it) },
                        onSaveBackup = { uri -> viewModel.saveBackup(uri) },
                        onShareBackup = { viewModel.shareBackup() },
                        onRestoreBackup = { uri -> viewModel.restoreBackup(uri) },
                        onOpenEditDeleteHistory = { navController.navigate(Routes.EDIT_DELETE_HISTORY) },
                        onLockNow = { viewModel.lockNow() },
                        onLogout = { viewModel.logout() },
                        onShowMessage = { viewModel.showMessage(it) }
                    )
                }
                composable(Routes.EDIT_DELETE_HISTORY) {
                    EditDeleteHistoryScreen(
                        auditLogs = auditLogs,
                        onRestoreRecord = { log -> viewModel.restoreRecord(log) },
                        onShowMessage = { viewModel.showMessage(it) }
                    )
                }
            }
        }
    }
}
