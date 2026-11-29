package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.local.TransactionEntity
import com.example.data.model.TransactionType
import com.example.ui.screens.AddEntryChooserSheet
import com.example.ui.screens.AddExpenseScreen
import com.example.ui.screens.AddIncomeScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.NotificationsSheet
import com.example.ui.screens.PlanningScreen
import com.example.ui.screens.ReportsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TransactionsScreen
import com.example.ui.screens.TransferMoneyScreen
import com.example.ui.theme.RupeeFlowTheme
import com.example.ui.theme.RupeeFlowThemeTokens
import com.example.viewmodel.RupeeFlowViewModel

private enum class AppTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    HOME("home", "Home", Icons.Filled.Home, Icons.Outlined.Home),
    LEDGER("ledger", "Ledger", Icons.Filled.ReceiptLong, Icons.Outlined.ReceiptLong),
    PLAN("plan", "Plan", Icons.Filled.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet),
    REPORTS("reports", "Reports", Icons.Filled.BarChart, Icons.Outlined.BarChart)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            RupeeFlowApp()
        }
    }
}

@Composable
fun RupeeFlowApp(
    viewModel: RupeeFlowViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    var activeTab by remember { mutableStateOf(AppTab.HOME) }
    var activeEntryScreen by remember { mutableStateOf<TransactionType?>(null) }
    var showingEntryChooser by remember { mutableStateOf(false) }
    var editingTransaction by remember { mutableStateOf<TransactionEntity?>(null) }
    var showingSettings by remember { mutableStateOf(false) }
    var showingNotifications by remember { mutableStateOf(false) }

    LaunchedEffect(state.statusMessage) {
        val msg = state.statusMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusMessage()
        }
    }

    RupeeFlowTheme(darkTheme = state.settings.darkTheme) {
        val tokens = RupeeFlowThemeTokens.colors

        val openEntry: (TransactionType, TransactionEntity?) -> Unit = { type, editing ->
            editingTransaction = editing
            showingSettings = false
            showingEntryChooser = false
            activeEntryScreen = type
        }

        val openEntryByName: (String, TransactionEntity?) -> Unit = { typeName, editing ->
            val resolved = TransactionType.entries.firstOrNull { it.name == typeName } ?: TransactionType.EXPENSE
            openEntry(resolved, editing)
        }

        val isShowingFullModalScreen = activeEntryScreen != null || showingSettings

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(tokens.canvas)
        ) {
            val isWideScreen = maxWidth >= 680.dp

            Scaffold(
                containerColor = tokens.canvas,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                bottomBar = {
                    if (!isWideScreen && !isShowingFullModalScreen) {
                        RupeeFlowBottomBar(
                            activeTab = activeTab,
                            onSelectTab = { activeTab = it },
                            onCenterAdd = { showingEntryChooser = true }
                        )
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (isWideScreen && !isShowingFullModalScreen) {
                        NavigationRail(
                            containerColor = tokens.card,
                            header = {
                                FloatingActionButton(
                                    onClick = { showingEntryChooser = true },
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary,
                                    shape = CircleShape,
                                    modifier = Modifier
                                        .padding(vertical = 12.dp)
                                        .testTag("rail_add_fab")
                                ) {
                                    Icon(Icons.Filled.Add, contentDescription = "Add transaction")
                                }
                            },
                            modifier = Modifier
                                .fillMaxHeight()
                                .statusBarsPadding()
                        ) {
                            AppTab.entries.forEach { tab ->
                                val selected = activeTab == tab
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { activeTab = tab },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label
                                        )
                                    },
                                    label = { Text(tab.label) },
                                    modifier = Modifier.testTag("rail_tab_${tab.route}")
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth()
                                .widthIn(max = 840.dp)
                        ) {
                            when {
                                activeEntryScreen == TransactionType.EXPENSE -> {
                                    AddExpenseScreen(
                                        state = state,
                                        editingTransaction = editingTransaction,
                                        onSave = { tx, recurring ->
                                            viewModel.saveTransaction(tx, recurring)
                                        },
                                        onAddCustomCategory = { viewModel.saveCategory(it) },
                                        onClose = {
                                            activeEntryScreen = null
                                            editingTransaction = null
                                        }
                                    )
                                }

                                activeEntryScreen == TransactionType.INCOME -> {
                                    AddIncomeScreen(
                                        state = state,
                                        editingTransaction = editingTransaction,
                                        onSave = { tx, recurring ->
                                            viewModel.saveTransaction(tx, recurring)
                                        },
                                        onAddCustomCategory = { viewModel.saveCategory(it) },
                                        onClose = {
                                            activeEntryScreen = null
                                            editingTransaction = null
                                        }
                                    )
                                }

                                activeEntryScreen == TransactionType.TRANSFER -> {
                                    TransferMoneyScreen(
                                        state = state,
                                        editingTransaction = editingTransaction,
                                        onSave = { tx -> viewModel.saveTransaction(tx, null) },
                                        onClose = {
                                            activeEntryScreen = null
                                            editingTransaction = null
                                        }
                                    )
                                }

                                showingSettings -> {
                                    SettingsScreen(
                                        state = state,
                                        onBack = { showingSettings = false },
                                        onSaveProfile = { n, e, t -> viewModel.updateProfile(n, e, t) },
                                        onSelectCurrency = { viewModel.updateCurrency(it) },
                                        onSelectDateFormat = { viewModel.updateDateFormat(it) },
                                        onSelectFinancialYear = { viewModel.updateFinancialYear(it) },
                                        onSetDarkTheme = { viewModel.setDarkTheme(it) },
                                        onSaveCategory = { viewModel.saveCategory(it) },
                                        onDeleteCategory = { viewModel.deleteCategory(it) },
                                        onExportBackupJson = { viewModel.exportBackupJson() },
                                        onRestoreBackupJson = { viewModel.restoreBackupJson(it) },
                                        onResetAllData = { viewModel.resetAllData() },
                                        onOpenAccounts = {
                                            showingSettings = false
                                            activeTab = AppTab.PLAN
                                        },
                                        onShowMessage = { viewModel.showStatus(it) }
                                    )
                                }

                                else -> {
                                    when (activeTab) {
                                        AppTab.HOME -> DashboardScreen(
                                            state = state,
                                            onToggleTheme = { viewModel.toggleTheme() },
                                            onOpenNotifications = { showingNotifications = true },
                                            onOpenSettings = { showingSettings = true },
                                            onOpenReports = { activeTab = AppTab.REPORTS },
                                            onOpenLedger = { activeTab = AppTab.LEDGER },
                                            onOpenPlanning = { activeTab = AppTab.PLAN },
                                            onOpenAddTransaction = { type -> openEntryByName(type, null) },
                                            onEditTransaction = { tx -> openEntryByName(tx.type, tx) },
                                            onSelectDateFilter = { range, s, e ->
                                                viewModel.setDashboardDateFilter(range, s, e)
                                            },
                                            onShiftMonth = { delta -> viewModel.shiftReferenceMonth(delta) },
                                            onSaveQuickBudgetLimit = { viewModel.saveBudget(it) },
                                            onSetDailyCap = { viewModel.setDailyCapOverride(it) }
                                        )

                                        AppTab.LEDGER -> {
                                            val filtered = remember(state) {
                                                viewModel.getFilteredTransactions(state)
                                            }
                                            TransactionsScreen(
                                                state = state,
                                                filteredTransactions = filtered,
                                                onUpdateFilter = { viewModel.updateLedgerFilter(it) },
                                                onAddTransaction = { type -> openEntryByName(type, null) },
                                                onEditTransaction = { tx -> openEntryByName(tx.type, tx) },
                                                onDuplicateTransaction = { viewModel.duplicateTransaction(it) },
                                                onDeleteTransaction = { viewModel.deleteTransaction(it) },
                                                onShowMessage = { viewModel.showStatus(it) }
                                            )
                                        }

                                        AppTab.PLAN -> PlanningScreen(
                                            state = state,
                                            onSaveAccount = { viewModel.saveAccount(it) },
                                            onDeleteAccount = { viewModel.deleteAccount(it) },
                                            onOpenTransfer = { openEntry(TransactionType.TRANSFER, null) },
                                            onViewAccountHistory = { accountId ->
                                                viewModel.updateLedgerFilter {
                                                    it.copy(
                                                        accountId = accountId,
                                                        dateRange = com.example.data.model.DateFilterRange.ALL_TIME
                                                    )
                                                }
                                                activeTab = AppTab.LEDGER
                                            },
                                            onSaveBudget = { viewModel.saveBudget(it) },
                                            onDeleteBudget = { viewModel.deleteBudget(it) },
                                            onSaveRecurring = { viewModel.saveRecurringRule(it) },
                                            onToggleRecurring = { viewModel.toggleRecurringRule(it) },
                                            onProcessSingleRecurring = { viewModel.processSingleRecurringNow(it) },
                                            onProcessAllDueRecurring = { viewModel.processAllDueRecurring() },
                                            onDeleteRecurring = { viewModel.deleteRecurringRule(it) },
                                            onSaveGoal = { viewModel.saveSavingsGoal(it) },
                                            onContributeGoal = { g, amt -> viewModel.contributeToGoal(g, amt) },
                                            onDeleteGoal = { viewModel.deleteSavingsGoal(it) }
                                        )

                                        AppTab.REPORTS -> ReportsScreen(
                                            state = state,
                                            onShowMessage = { viewModel.showStatus(it) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (showingEntryChooser) {
                AddEntryChooserSheet(
                    onAddExpense = { openEntry(TransactionType.EXPENSE, null) },
                    onAddIncome = { openEntry(TransactionType.INCOME, null) },
                    onTransferMoney = { openEntry(TransactionType.TRANSFER, null) },
                    onDismiss = { showingEntryChooser = false }
                )
            }

            if (showingNotifications) {
                NotificationsSheet(
                    notifications = state.notifications,
                    onDismiss = { showingNotifications = false }
                )
            }
        }
    }
}

@Composable
private fun RupeeFlowBottomBar(
    activeTab: AppTab,
    onSelectTab: (AppTab) -> Unit,
    onCenterAdd: () -> Unit
) {
    val tokens = RupeeFlowThemeTokens.colors
    Surface(
        color = tokens.card,
        tonalElevation = 4.dp,
        shadowElevation = 8.dp,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            BottomTabItem(
                tab = AppTab.HOME,
                selected = activeTab == AppTab.HOME,
                onClick = { onSelectTab(AppTab.HOME) }
            )
            BottomTabItem(
                tab = AppTab.LEDGER,
                selected = activeTab == AppTab.LEDGER,
                onClick = { onSelectTab(AppTab.LEDGER) }
            )

            // Prominent Emerald Center Add Expense / Income FAB
            Surface(
                modifier = Modifier
                    .size(54.dp)
                    .clip(CircleShape)
                    .clickable { onCenterAdd() }
                    .testTag("bottom_add_button"),
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary,
                shadowElevation = 4.dp
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = "Add new transaction",
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }

            BottomTabItem(
                tab = AppTab.PLAN,
                selected = activeTab == AppTab.PLAN,
                onClick = { onSelectTab(AppTab.PLAN) }
            )
            BottomTabItem(
                tab = AppTab.REPORTS,
                selected = activeTab == AppTab.REPORTS,
                onClick = { onSelectTab(AppTab.REPORTS) }
            )
        }
    }
}

@Composable
private fun BottomTabItem(
    tab: AppTab,
    selected: Boolean,
    onClick: () -> Unit
) {
    val tokens = RupeeFlowThemeTokens.colors
    Column(
        modifier = Modifier
            .defaultMinSize(minWidth = 56.dp, minHeight = 48.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable { onClick() }
            .padding(horizontal = 8.dp, vertical = 4.dp)
            .testTag("nav_tab_${tab.route}"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .clip(CircleShape)
                .background(if (selected) tokens.mintChipBg else androidx.compose.ui.graphics.Color.Transparent)
                .padding(horizontal = 12.dp, vertical = 4.dp)
        ) {
            Icon(
                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                contentDescription = tab.label,
                tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp)
            )
        }
        Text(
            text = tab.label,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
