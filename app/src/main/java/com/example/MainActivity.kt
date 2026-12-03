package com.example

import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.lifecycleScope
import androidx.compose.foundation.BorderStroke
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
import com.example.ui.components.AdMobBannerSection
import com.example.ui.components.FriendsQuickActionSheet
import com.example.ui.components.GlobalContextFab
import com.example.ui.components.GlobalFabContext
import com.example.ui.components.HomeQuickActionSheet
import com.example.ui.components.MoreQuickActionSheet
import com.example.ui.screens.AddExpenseScreen
import com.example.ui.screens.AddGroupExpenseScreen
import com.example.ui.screens.AddIncomeScreen
import com.example.ui.screens.CategoriesManagementScreen
import com.example.ui.screens.CreateEditGroupDialog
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
import com.example.ui.screens.UdharContactEditorDialog
import com.example.ui.screens.UdharKhataScreen
import com.example.ui.screens.UdharTransactionEditorDialog
import com.example.ui.theme.RupeeFlowTheme
import com.example.ui.theme.RupeeFlowThemeTokens
import com.example.util.AdMobConfig
import com.example.util.GroupExpenseWithSplits
import com.example.viewmodel.RupeeFlowViewModel
import com.google.android.gms.ads.MobileAds
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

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
        if (!Build.FINGERPRINT.equals("robolectric", ignoreCase = true)) {
            lifecycleScope.launch(Dispatchers.IO) {
                runCatching { MobileAds.initialize(this@MainActivity) {} }
            }
        }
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

    // Primary Navigation State
    var activeTab by remember { mutableStateOf(AppTab.HOME) }
    var activeMoreScreen by remember { mutableStateOf<MoreDestination?>(null) }

    // Lifted Len-Den (Friends & Groups) Sub-Screen State for Global Context-Aware FAB
    var lenDenSegment by remember { mutableStateOf("contacts") }
    var selectedUdharContactId by remember { mutableStateOf<Long?>(null) }
    var selectedGroupId by remember { mutableStateOf<Long?>(null) }

    // Full-Screen Entry Form State
    var activeEntryScreen by remember { mutableStateOf<TransactionType?>(null) }
    var expenseInitialCaptureMode by remember { mutableStateOf("manual") }
    var editingTransaction by remember { mutableStateOf<TransactionEntity?>(null) }
    var activeGroupExpenseGroupId by remember { mutableStateOf<Long?>(null) }
    var editingGroupExpense by remember { mutableStateOf<GroupExpenseWithSplits?>(null) }

    // Global Context-Aware Quick-Action Sheets & Dialogs
    var showingHomeFabMenu by remember { mutableStateOf(false) }
    var showingFriendsFabMenu by remember { mutableStateOf(false) }
    var showingMoreFabMenu by remember { mutableStateOf(false) }
    var showingAddFriendDialog by remember { mutableStateOf(false) }
    var showingCreateGroupDialog by remember { mutableStateOf(false) }
    var activeQuickUdharType by remember { mutableStateOf<UdharTransactionType?>(null) }
    var lockedUdharContactId by remember { mutableStateOf<Long?>(null) }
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

        val openEntry: (TransactionType, TransactionEntity?, String) -> Unit = { type, editing, captureMode ->
            editingTransaction = editing
            expenseInitialCaptureMode = captureMode
            showingHomeFabMenu = false
            showingFriendsFabMenu = false
            showingMoreFabMenu = false
            activeEntryScreen = if (type == TransactionType.INCOME) TransactionType.INCOME else TransactionType.EXPENSE
        }

        val openEntryByName: (String, TransactionEntity?) -> Unit = { typeName, editing ->
            val resolved = if (typeName == TransactionType.INCOME.name) TransactionType.INCOME else TransactionType.EXPENSE
            openEntry(resolved, editing, "manual")
        }

        val isAnyModalOrFormOpen = activeEntryScreen != null ||
            activeGroupExpenseGroupId != null ||
            showingHomeFabMenu ||
            showingFriendsFabMenu ||
            showingMoreFabMenu ||
            showingAddFriendDialog ||
            showingCreateGroupDialog ||
            activeQuickUdharType != null ||
            showingNotifications

        val isShowingFullScreen = activeEntryScreen != null ||
            activeGroupExpenseGroupId != null ||
            activeMoreScreen != null

        // Single Global Context-Aware FAB Context Resolution
        val fabContext: GlobalFabContext = when {
            isAnyModalOrFormOpen -> GlobalFabContext.HIDDEN
            activeMoreScreen != null -> when (activeMoreScreen!!) {
                MoreDestination.LEDGER -> GlobalFabContext.LEDGER
                MoreDestination.FRIENDS -> if (selectedUdharContactId != null) {
                    GlobalFabContext.FRIEND_DETAIL
                } else {
                    GlobalFabContext.FRIENDS
                }
                MoreDestination.GROUPS -> if (selectedGroupId != null) {
                    GlobalFabContext.GROUP_DETAIL
                } else {
                    GlobalFabContext.GROUPS
                }
                else -> GlobalFabContext.HIDDEN
            }
            else -> when (activeTab) {
                AppTab.HOME -> GlobalFabContext.HOME
                AppTab.EXPENSE -> GlobalFabContext.EXPENSE
                AppTab.INCOME -> GlobalFabContext.INCOME
                AppTab.LEN_DEN -> if (lenDenSegment == "groups") {
                    if (selectedGroupId != null) GlobalFabContext.GROUP_DETAIL else GlobalFabContext.GROUPS
                } else {
                    if (selectedUdharContactId != null) GlobalFabContext.FRIEND_DETAIL else GlobalFabContext.FRIENDS
                }
                AppTab.MORE -> GlobalFabContext.MORE
            }
        }

        val onGlobalFabClick: () -> Unit = {
            when (fabContext) {
                GlobalFabContext.HOME -> showingHomeFabMenu = true
                GlobalFabContext.EXPENSE -> openEntry(TransactionType.EXPENSE, null, "manual")
                GlobalFabContext.INCOME -> openEntry(TransactionType.INCOME, null, "manual")
                GlobalFabContext.FRIENDS -> showingFriendsFabMenu = true
                GlobalFabContext.FRIEND_DETAIL -> {
                    lockedUdharContactId = selectedUdharContactId
                    activeQuickUdharType = UdharTransactionType.LENT
                }
                GlobalFabContext.GROUPS -> showingCreateGroupDialog = true
                GlobalFabContext.GROUP_DETAIL -> {
                    val gid = selectedGroupId
                    if (gid != null) {
                        editingGroupExpense = null
                        activeGroupExpenseGroupId = gid
                    }
                }
                GlobalFabContext.MORE,
                GlobalFabContext.LEDGER -> showingMoreFabMenu = true
                GlobalFabContext.HIDDEN -> Unit
            }
        }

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
                floatingActionButton = {
                    GlobalContextFab(
                        context = fabContext,
                        visible = !isAnyModalOrFormOpen,
                        onClick = onGlobalFabClick
                    )
                },
                bottomBar = {
                    val showHomeBanner = activeTab == AppTab.HOME && !isShowingFullScreen
                    if (!isShowingFullScreen && (!isWideScreen || showHomeBanner)) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            if (showHomeBanner) {
                                AdMobBannerSection(
                                    adUnitId = AdMobConfig.HOME_DASHBOARD_BANNER_ID,
                                    testTag = "home_dashboard_banner_ad",
                                    applyNavigationBarsPadding = isWideScreen
                                )
                            }
                            if (!isWideScreen) {
                                HisabKhataBottomBar(
                                    activeTab = activeTab,
                                    onSelectTab = { tab -> activeTab = tab }
                                )
                            }
                        }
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
                            val activeGroupForExpense = remember(activeGroupExpenseGroupId, state.groups) {
                                activeGroupExpenseGroupId?.let { id ->
                                    state.groups.firstOrNull { it.group.id == id }
                                }
                            }

                            when {
                                activeGroupForExpense != null -> {
                                    AddGroupExpenseScreen(
                                        summary = activeGroupForExpense,
                                        categories = state.expenseCategories.map { it.name },
                                        existingContacts = state.udharContacts.map { it.contact },
                                        existing = editingGroupExpense,
                                        currency = state.settings.currency,
                                        datePattern = state.settings.dateFormat.pattern,
                                        onAddMember = { viewModel.addGroupMember(it) },
                                        onSave = { exp, splits ->
                                            viewModel.saveGroupExpense(exp, splits)
                                            activeGroupExpenseGroupId = null
                                            editingGroupExpense = null
                                        },
                                        onClose = {
                                            activeGroupExpenseGroupId = null
                                            editingGroupExpense = null
                                        }
                                    )
                                }

                                activeEntryScreen == TransactionType.EXPENSE -> {
                                    AddExpenseScreen(
                                        state = state,
                                        editingTransaction = editingTransaction,
                                        initialCaptureMode = expenseInitialCaptureMode,
                                        onSave = { tx, recurring -> viewModel.saveTransaction(tx, recurring) },
                                        onAddCustomCategory = { viewModel.saveCategory(it) },
                                        onClose = {
                                            activeEntryScreen = null
                                            editingTransaction = null
                                            expenseInitialCaptureMode = "manual"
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
                                            activeSegment = "contacts",
                                            onSegmentChange = { seg ->
                                                if (seg == "groups") {
                                                    selectedUdharContactId = null
                                                    activeMoreScreen = MoreDestination.GROUPS
                                                }
                                            },
                                            selectedContactId = selectedUdharContactId,
                                            onSelectContact = { selectedUdharContactId = it },
                                            selectedGroupId = selectedGroupId,
                                            onSelectGroup = { selectedGroupId = it },
                                            onRequestAddFriend = { showingAddFriendDialog = true },
                                            onRequestCreateGroup = { showingCreateGroupDialog = true },
                                            onRequestAddGroupExpense = { gid ->
                                                editingGroupExpense = null
                                                activeGroupExpenseGroupId = gid
                                            },
                                            onRequestEditGroupExpense = { gid, exp ->
                                                editingGroupExpense = exp
                                                activeGroupExpenseGroupId = gid
                                            },
                                            onBack = {
                                                selectedUdharContactId = null
                                                activeMoreScreen = null
                                            },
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
                                            activeSegment = "groups",
                                            onSegmentChange = { seg ->
                                                if (seg == "contacts") {
                                                    selectedGroupId = null
                                                    activeMoreScreen = MoreDestination.FRIENDS
                                                }
                                            },
                                            selectedContactId = selectedUdharContactId,
                                            onSelectContact = { selectedUdharContactId = it },
                                            selectedGroupId = selectedGroupId,
                                            onSelectGroup = { selectedGroupId = it },
                                            onRequestAddFriend = { showingAddFriendDialog = true },
                                            onRequestCreateGroup = { showingCreateGroupDialog = true },
                                            onRequestAddGroupExpense = { gid ->
                                                editingGroupExpense = null
                                                activeGroupExpenseGroupId = gid
                                            },
                                            onRequestEditGroupExpense = { gid, exp ->
                                                editingGroupExpense = exp
                                                activeGroupExpenseGroupId = gid
                                            },
                                            onBack = {
                                                selectedGroupId = null
                                                activeMoreScreen = null
                                            },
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
                                            onOpenUdhar = {
                                                lenDenSegment = "contacts"
                                                selectedUdharContactId = null
                                                selectedGroupId = null
                                                activeTab = AppTab.LEN_DEN
                                            },
                                            onOpenRepeats = { activeMoreScreen = MoreDestination.REPEATS },
                                            onOpenAddTransaction = { type -> openEntryByName(type, null) },
                                            onOpenQuickExpenseMode = { mode ->
                                                openEntry(TransactionType.EXPENSE, null, mode)
                                            },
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
                                            onAddExpense = { openEntry(TransactionType.EXPENSE, null, "manual") },
                                            onEditExpense = { tx -> openEntry(TransactionType.EXPENSE, tx, "manual") },
                                            onDeleteExpense = { viewModel.deleteTransaction(it) }
                                        )

                                        AppTab.INCOME -> IncomeTabScreen(
                                            state = state,
                                            onAddIncome = { openEntry(TransactionType.INCOME, null, "manual") },
                                            onEditIncome = { tx -> openEntry(TransactionType.INCOME, tx, "manual") },
                                            onDeleteIncome = { viewModel.deleteTransaction(it) }
                                        )

                                        AppTab.LEN_DEN -> UdharKhataScreen(
                                            state = state,
                                            activeSegment = lenDenSegment,
                                            onSegmentChange = { seg -> lenDenSegment = seg },
                                            selectedContactId = selectedUdharContactId,
                                            onSelectContact = { selectedUdharContactId = it },
                                            selectedGroupId = selectedGroupId,
                                            onSelectGroup = { selectedGroupId = it },
                                            onRequestAddFriend = { showingAddFriendDialog = true },
                                            onRequestCreateGroup = { showingCreateGroupDialog = true },
                                            onRequestAddGroupExpense = { gid ->
                                                editingGroupExpense = null
                                                activeGroupExpenseGroupId = gid
                                            },
                                            onRequestEditGroupExpense = { gid, exp ->
                                                editingGroupExpense = exp
                                                activeGroupExpenseGroupId = gid
                                            },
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
                                            onNavigate = { dest ->
                                                if (dest == MoreDestination.FRIENDS) {
                                                    selectedUdharContactId = null
                                                } else if (dest == MoreDestination.GROUPS) {
                                                    selectedGroupId = null
                                                }
                                                activeMoreScreen = dest
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Context-Aware Quick-Action Bottom Sheets
            if (showingHomeFabMenu) {
                HomeQuickActionSheet(
                    onAddExpense = { openEntry(TransactionType.EXPENSE, null, "manual") },
                    onAddIncome = { openEntry(TransactionType.INCOME, null, "manual") },
                    onAddLenDen = {
                        lockedUdharContactId = null
                        activeQuickUdharType = UdharTransactionType.LENT
                    },
                    onDismiss = { showingHomeFabMenu = false }
                )
            }

            if (showingFriendsFabMenu) {
                FriendsQuickActionSheet(
                    onAddFriend = { showingAddFriendDialog = true },
                    onAddLenDen = {
                        lockedUdharContactId = null
                        activeQuickUdharType = UdharTransactionType.LENT
                    },
                    onDismiss = { showingFriendsFabMenu = false }
                )
            }

            if (showingMoreFabMenu) {
                MoreQuickActionSheet(
                    onAddExpense = { openEntry(TransactionType.EXPENSE, null, "manual") },
                    onAddIncome = { openEntry(TransactionType.INCOME, null, "manual") },
                    onAddLenDen = {
                        lockedUdharContactId = null
                        activeQuickUdharType = UdharTransactionType.LENT
                    },
                    onCreateGroup = { showingCreateGroupDialog = true },
                    onDismiss = { showingMoreFabMenu = false }
                )
            }

            // Global Add Friend Dialog
            if (showingAddFriendDialog) {
                UdharContactEditorDialog(
                    existing = null,
                    onSave = { contact ->
                        viewModel.saveUdharContact(contact, null)
                        showingAddFriendDialog = false
                    },
                    onDismiss = { showingAddFriendDialog = false }
                )
            }

            // Global Create New Group Dialog
            if (showingCreateGroupDialog) {
                CreateEditGroupDialog(
                    existingGroup = null,
                    existingContacts = state.udharContacts.map { it.contact },
                    currentUserName = state.settings.userName.ifBlank { "You" },
                    onSave = { grp, members ->
                        viewModel.saveGroup(grp, members, null)
                        showingCreateGroupDialog = false
                    },
                    onDismiss = { showingCreateGroupDialog = false }
                )
            }

            // Global Add Len-Den Transaction Dialog
            activeQuickUdharType?.let { udharType ->
                UdharTransactionEditorDialog(
                    initialType = udharType,
                    contacts = state.udharContacts.map { it.contact },
                    lockedContactId = lockedUdharContactId,
                    existing = null,
                    currency = state.settings.currency,
                    datePattern = state.settings.dateFormat.pattern,
                    onCreateContactInline = { contact, onCreated ->
                        viewModel.saveUdharContact(contact, onCreated)
                    },
                    onSave = { tx ->
                        viewModel.saveUdharTransaction(tx)
                        activeQuickUdharType = null
                        lockedUdharContactId = null
                    },
                    onDismiss = {
                        activeQuickUdharType = null
                        lockedUdharContactId = null
                    }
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
 * Clean 5-Tab Bottom Navigation:
 * Home | Expense | Income | Len-Den | More
 * (Primary creation is handled by the Global Context-Aware Orange (+) FAB above.)
 */
@Composable
private fun HisabKhataBottomBar(
    activeTab: AppTab,
    onSelectTab: (AppTab) -> Unit
) {
    val tokens = RupeeFlowThemeTokens.colors
    Surface(
        color = tokens.card,
        tonalElevation = 2.dp,
        shadowElevation = 10.dp,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        border = BorderStroke(1.dp, tokens.border.copy(alpha = 0.65f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            AppTab.entries.forEach { tab ->
                BottomTabItem(
                    tab = tab,
                    selected = activeTab == tab,
                    onClick = { onSelectTab(tab) },
                    modifier = Modifier.weight(1f)
                )
            }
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
            .defaultMinSize(minHeight = 52.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable { onClick() }
            .padding(vertical = 4.dp)
            .testTag("nav_tab_${tab.route}"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .clip(CircleShape)
                .background(if (selected) tokens.accentChipBg else Color.Transparent)
                .padding(horizontal = 14.dp, vertical = 4.dp)
        ) {
            Icon(
                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                contentDescription = tab.label,
                tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(21.dp)
            )
        }
        Text(
            text = tab.label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 11.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            ),
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
