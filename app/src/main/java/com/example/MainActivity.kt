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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.People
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.local.TransactionEntity
import com.example.data.model.DateFilterRange
import com.example.data.model.TransactionType
import com.example.data.model.UdharTransactionType
import com.example.ui.screens.AddEntryChooserSheet
import com.example.ui.screens.AddExpenseScreen
import com.example.ui.screens.AddIncomeScreen
import com.example.ui.screens.CategoriesManagementScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.ExpenseTabScreen
import com.example.ui.screens.HelpSupportScreen
import com.example.ui.screens.ImportExportScreen
import com.example.ui.screens.IncomeTabScreen
import com.example.ui.screens.MoreDestination
import com.example.ui.screens.MoreScreen
import com.example.ui.screens.NotificationsSheet
import com.example.ui.screens.PlanningScreen
import com.example.ui.screens.ReportsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TransactionsScreen
import com.example.ui.screens.UdharKhataScreen
import com.example.ui.screens.UdharTransactionEditorDialog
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
    EXPENSE("expense", "Expense", Icons.Filled.ArrowUpward, Icons.Outlined.ArrowUpward),
    INCOME("income", "Income", Icons.Filled.ArrowDownward, Icons.Outlined.ArrowDownward),
    LEN_DEN("len_den", "Len-Den", Icons.Filled.People, Icons.Outlined.People),
    MORE("more", "More", Icons.Filled.GridView, Icons.Outlined.GridView)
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
    var activeMoreScreen by remember { mutableStateOf<MoreDestination?>(null) }
    var activeEntryScreen by remember { mutableStateOf<TransactionType?>(null) }
    var activeQuickUdharType by remember { mutableStateOf<UdharTransactionType?>(null) }
    var showingEntryChooser by remember { mutableStateOf(false) }
    var editingTransaction by remember { mutableStateOf<TransactionEntity?>(null) }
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
            showingEntryChooser = false
            activeEntryScreen = if (type == TransactionType.INCOME) TransactionType.INCOME else TransactionType.EXPENSE
        }

        val openEntryByName: (String, TransactionEntity?) -> Unit = { typeName, editing ->
            val resolved = if (typeName == TransactionType.INCOME.name) TransactionType.INCOME else TransactionType.EXPENSE
            openEntry(resolved, editing)
        }

        val isShowingFullScreen = activeEntryScreen != null || activeMoreScreen != null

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
                    if (!isWideScreen && !isShowingFullScreen) {
                        HisabKhataBottomBar(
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
                    if (isWideScreen && !isShowingFullScreen) {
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
                                    Icon(Icons.Filled.Add, contentDescription = "Quick transaction")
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
                                        onSave = { tx, recurring -> viewModel.saveTransaction(tx, recurring) },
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
                                        onSave = { tx, recurring -> viewModel.saveTransaction(tx, recurring) },
                                        onAddCustomCategory = { viewModel.saveCategory(it) },
                                        onSaveAccount = { viewModel.saveAccount(it) },
                                        onClose = {
                                            activeEntryScreen = null
                                            editingTransaction = null
                                        }
                                    )
                                }

                                activeMoreScreen != null -> {
                                    when (activeMoreScreen!!) {
                                        MoreDestination.LEDGER -> {
                                            val filtered = remember(state) {
                                                viewModel.getFilteredTransactions(state)
                                            }
                                            TransactionsScreen(
                                                state = state,
                                                filteredTransactions = filtered,
                                                onBack = { activeMoreScreen = null },
                                                onUpdateFilter = { viewModel.updateLedgerFilter(it) },
                                                onAddTransaction = { type -> openEntryByName(type, null) },
                                                onEditTransaction = { tx -> openEntryByName(tx.type, tx) },
                                                onDuplicateTransaction = { viewModel.duplicateTransaction(it) },
                                                onDeleteTransaction = { viewModel.deleteTransaction(it) },
                                                onDeleteUdharTransaction = { viewModel.deleteUdharTransaction(it) },
                                                onDeleteGroupExpense = { viewModel.deleteGroupExpense(it) },
                                                onShowMessage = { viewModel.showStatus(it) }
                                            )
                                        }

                                        MoreDestination.FRIENDS -> UdharKhataScreen(
                                            state = state,
                                            initialSegment = "contacts",
                                            onBack = { activeMoreScreen = null },
                                            onSaveContact = { c, cb -> viewModel.saveUdharContact(c, cb) },
                                            onDeleteContact = { viewModel.deleteUdharContact(it) },
                                            onSaveUdharTransaction = { viewModel.saveUdharTransaction(it) },
                                            onDeleteUdharTransaction = { viewModel.deleteUdharTransaction(it) },
                                            onMarkContactSettled = { id, bal -> viewModel.markUdharContactSettled(id, bal) },
                                            onSaveGroup = { g, m, cb -> viewModel.saveGroup(g, m, cb) },
                                            onAddGroupMember = { viewModel.addGroupMember(it) },
                                            onDeleteGroupMember = { viewModel.deleteGroupMember(it) },
                                            onDeleteGroup = { viewModel.deleteGroup(it) },
                                            onSaveGroupExpense = { e, s -> viewModel.saveGroupExpense(e, s) },
                                            onDeleteGroupExpense = { viewModel.deleteGroupExpense(it) }
                                        )

                                        MoreDestination.GROUPS -> UdharKhataScreen(
                                            state = state,
                                            initialSegment = "groups",
                                            onBack = { activeMoreScreen = null },
                                            onSaveContact = { c, cb -> viewModel.saveUdharContact(c, cb) },
                                            onDeleteContact = { viewModel.deleteUdharContact(it) },
                                            onSaveUdharTransaction = { viewModel.saveUdharTransaction(it) },
                                            onDeleteUdharTransaction = { viewModel.deleteUdharTransaction(it) },
                                            onMarkContactSettled = { id, bal -> viewModel.markUdharContactSettled(id, bal) },
                                            onSaveGroup = { g, m, cb -> viewModel.saveGroup(g, m, cb) },
                                            onAddGroupMember = { viewModel.addGroupMember(it) },
                                            onDeleteGroupMember = { viewModel.deleteGroupMember(it) },
                                            onDeleteGroup = { viewModel.deleteGroup(it) },
                                            onSaveGroupExpense = { e, s -> viewModel.saveGroupExpense(e, s) },
                                            onDeleteGroupExpense = { viewModel.deleteGroupExpense(it) }
                                        )

                                        MoreDestination.REPEATS,
                                        MoreDestination.PAYMENT_ACCOUNTS,
                                        MoreDestination.BUDGET_SETTINGS -> {
                                            val tab = when (activeMoreScreen) {
                                                MoreDestination.REPEATS -> "recurring"
                                                MoreDestination.BUDGET_SETTINGS -> "budgets"
                                                else -> "accounts"
                                            }
                                            PlanningScreen(
                                                state = state,
                                                initialTab = tab,
                                                onBack = { activeMoreScreen = null },
                                                onSaveAccount = { viewModel.saveAccount(it) },
                                                onDeleteAccount = { viewModel.deleteAccount(it) },
                                                onViewAccountHistory = { accountId ->
                                                    viewModel.updateLedgerFilter {
                                                        it.copy(accountId = accountId, dateRange = DateFilterRange.ALL_TIME)
                                                    }
                                                    activeMoreScreen = MoreDestination.LEDGER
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
                                        }

                                        MoreDestination.CATEGORIES -> CategoriesManagementScreen(
                                            state = state,
                                            onBack = { activeMoreScreen = null },
                                            onSaveCategory = { viewModel.saveCategory(it) },
                                            onDeleteCategory = { viewModel.deleteCategory(it) }
                                        )

                                        MoreDestination.REPORTS -> ReportsScreen(
                                            state = state,
                                            onBack = { activeMoreScreen = null },
                                            onShowMessage = { viewModel.showStatus(it) }
                                        )

                                        MoreDestination.BACKUP_RESTORE -> ImportExportScreen(
                                            state = state,
                                            title = "Backup & Restore",
                                            onBack = { activeMoreScreen = null },
                                            onExportBackupJson = { viewModel.exportBackupJson() },
                                            onRestoreBackupJson = { viewModel.restoreBackupJson(it) },
                                            onShowMessage = { viewModel.showStatus(it) }
                                        )

                                        MoreDestination.IMPORT_EXPORT -> ImportExportScreen(
                                            state = state,
                                            title = "Import / Export",
                                            onBack = { activeMoreScreen = null },
                                            onExportBackupJson = { viewModel.exportBackupJson() },
                                            onRestoreBackupJson = { viewModel.restoreBackupJson(it) },
                                            onShowMessage = { viewModel.showStatus(it) }
                                        )

                                        MoreDestination.APP_SETTINGS -> SettingsScreen(
                                            state = state,
                                            onBack = { activeMoreScreen = null },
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
                                            onOpenAccounts = { activeMoreScreen = MoreDestination.PAYMENT_ACCOUNTS },
                                            onShowMessage = { viewModel.showStatus(it) }
                                        )

                                        MoreDestination.HELP_SUPPORT -> HelpSupportScreen(
                                            onBack = { activeMoreScreen = null }
                                        )
                                    }
                                }

                                else -> {
                                    when (activeTab) {
                                        AppTab.HOME -> DashboardScreen(
                                            state = state,
                                            onToggleTheme = { viewModel.toggleTheme() },
                                            onOpenNotifications = { showingNotifications = true },
                                            onOpenSettings = { activeMoreScreen = MoreDestination.APP_SETTINGS },
                                            onOpenReports = { activeMoreScreen = MoreDestination.REPORTS },
                                            onOpenLedger = { activeMoreScreen = MoreDestination.LEDGER },
                                            onOpenUdhar = { activeTab = AppTab.LEN_DEN },
                                            onOpenAddTransaction = { type -> openEntryByName(type, null) },
                                            onEditTransaction = { tx -> openEntryByName(tx.type, tx) },
                                            onDeleteTransaction = { viewModel.deleteTransaction(it) },
                                            onSelectDateFilter = { range, s, e ->
                                                viewModel.setDashboardDateFilter(range, s, e)
                                            },
                                            onShiftMonth = { delta -> viewModel.shiftReferenceMonth(delta) },
                                            onSaveQuickBudgetLimit = { viewModel.saveBudget(it) }
                                        )

                                        AppTab.EXPENSE -> ExpenseTabScreen(
                                            state = state,
                                            onAddExpense = { openEntry(TransactionType.EXPENSE, null) },
                                            onEditExpense = { tx -> openEntry(TransactionType.EXPENSE, tx) },
                                            onDeleteExpense = { viewModel.deleteTransaction(it) }
                                        )

                                        AppTab.INCOME -> IncomeTabScreen(
                                            state = state,
                                            onAddIncome = { openEntry(TransactionType.INCOME, null) },
                                            onEditIncome = { tx -> openEntry(TransactionType.INCOME, tx) },
                                            onDeleteIncome = { viewModel.deleteTransaction(it) }
                                        )

                                        AppTab.LEN_DEN -> UdharKhataScreen(
                                            state = state,
                                            initialSegment = "contacts",
                                            onBack = null,
                                            onSaveContact = { c, cb -> viewModel.saveUdharContact(c, cb) },
                                            onDeleteContact = { viewModel.deleteUdharContact(it) },
                                            onSaveUdharTransaction = { viewModel.saveUdharTransaction(it) },
                                            onDeleteUdharTransaction = { viewModel.deleteUdharTransaction(it) },
                                            onMarkContactSettled = { id, bal -> viewModel.markUdharContactSettled(id, bal) },
                                            onSaveGroup = { g, m, cb -> viewModel.saveGroup(g, m, cb) },
                                            onAddGroupMember = { viewModel.addGroupMember(it) },
                                            onDeleteGroupMember = { viewModel.deleteGroupMember(it) },
                                            onDeleteGroup = { viewModel.deleteGroup(it) },
                                            onSaveGroupExpense = { e, s -> viewModel.saveGroupExpense(e, s) },
                                            onDeleteGroupExpense = { viewModel.deleteGroupExpense(it) }
                                        )

                                        AppTab.MORE -> MoreScreen(
                                            state = state,
                                            onNavigate = { dest -> activeMoreScreen = dest }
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
                    onAddUdharLent = { activeQuickUdharType = UdharTransactionType.LENT },
                    onAddUdharBorrowed = { activeQuickUdharType = UdharTransactionType.BORROWED },
                    onRecordPaymentReceived = { activeQuickUdharType = UdharTransactionType.PAYMENT_RECEIVED },
                    onRecordPaymentGiven = { activeQuickUdharType = UdharTransactionType.PAYMENT_GIVEN },
                    onDismiss = { showingEntryChooser = false }
                )
            }

            activeQuickUdharType?.let { udharType ->
                UdharTransactionEditorDialog(
                    initialType = udharType,
                    contacts = state.udharContacts.map { it.contact },
                    lockedContactId = null,
                    existing = null,
                    currency = state.settings.currency,
                    datePattern = state.settings.dateFormat.pattern,
                    onCreateContactInline = { contact, onCreated ->
                        viewModel.saveUdharContact(contact, onCreated)
                    },
                    onSave = { tx ->
                        viewModel.saveUdharTransaction(tx)
                        activeQuickUdharType = null
                    },
                    onDismiss = { activeQuickUdharType = null }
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

/**
 * Redesigned Bottom Navigation:
 * Home | Expense | Income | (+) | Len-Den | More
 */
@Composable
private fun HisabKhataBottomBar(
    activeTab: AppTab,
    onSelectTab: (AppTab) -> Unit,
    onCenterAdd: () -> Unit
) {
    val tokens = RupeeFlowThemeTokens.colors
    Surface(
        color = tokens.card,
        tonalElevation = 4.dp,
        shadowElevation = 10.dp,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 4.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            BottomTabItem(
                tab = AppTab.HOME,
                selected = activeTab == AppTab.HOME,
                onClick = { onSelectTab(AppTab.HOME) },
                modifier = Modifier.weight(1f)
            )
            BottomTabItem(
                tab = AppTab.EXPENSE,
                selected = activeTab == AppTab.EXPENSE,
                onClick = { onSelectTab(AppTab.EXPENSE) },
                modifier = Modifier.weight(1f)
            )
            BottomTabItem(
                tab = AppTab.INCOME,
                selected = activeTab == AppTab.INCOME,
                onClick = { onSelectTab(AppTab.INCOME) },
                modifier = Modifier.weight(1f)
            )

            // Prominent Emerald Floating (+) Quick Transaction Button
            Box(
                modifier = Modifier.padding(horizontal = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .clickable { onCenterAdd() }
                        .testTag("bottom_add_button"),
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary,
                    shadowElevation = 5.dp
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = "Quick transaction menu",
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }
            }

            BottomTabItem(
                tab = AppTab.LEN_DEN,
                selected = activeTab == AppTab.LEN_DEN,
                onClick = { onSelectTab(AppTab.LEN_DEN) },
                modifier = Modifier.weight(1f)
            )
            BottomTabItem(
                tab = AppTab.MORE,
                selected = activeTab == AppTab.MORE,
                onClick = { onSelectTab(AppTab.MORE) },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun BottomTabItem(
    tab: AppTab,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = RupeeFlowThemeTokens.colors
    Column(
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable { onClick() }
            .padding(vertical = 4.dp)
            .testTag("nav_tab_${tab.route}"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .clip(CircleShape)
                .background(if (selected) tokens.mintChipBg else Color.Transparent)
                .padding(horizontal = 8.dp, vertical = 3.dp)
        ) {
            Icon(
                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                contentDescription = tab.label,
                tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }
        Text(
            text = tab.label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 10.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            ),
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
