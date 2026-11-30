package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AccountEntity
import com.example.data.local.BudgetEntity
import com.example.data.local.CategoryEntity
import com.example.data.local.ExpenseGroupEntity
import com.example.data.local.GroupExpenseEntity
import com.example.data.local.GroupExpenseSplitEntity
import com.example.data.local.GroupMemberEntity
import com.example.data.local.RecurringRuleEntity
import com.example.data.local.RupeeFlowDatabase
import com.example.data.local.SavingsGoalEntity
import com.example.data.local.TransactionEntity
import com.example.data.local.UdharContactEntity
import com.example.data.local.UdharTransactionEntity
import com.example.data.model.AccountType
import com.example.data.model.BudgetPeriod
import com.example.data.model.CurrencyOption
import com.example.data.model.DateFilterRange
import com.example.data.model.DateFormatOption
import com.example.data.model.FinancialYearStart
import com.example.data.model.SortOption
import com.example.data.model.TransactionType
import com.example.data.preferences.SettingsDataStore
import com.example.data.preferences.UserSettings
import com.example.data.repository.FinanceRepository
import com.example.util.CurrencyFormatter
import com.example.util.DateUtils
import com.example.util.UdharAndGroupCalculator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.Locale
import kotlin.math.roundToInt

private data class FilterControlState(
    val referenceMonthMillis: Long = System.currentTimeMillis(),
    val dashboardDateFilter: DateFilterRange = DateFilterRange.THIS_MONTH,
    val dashboardCustomStartMillis: Long? = null,
    val dashboardCustomEndMillis: Long? = null,
    val ledgerFilter: LedgerFilterState = LedgerFilterState(),
    val statusMessage: String? = null
)

private data class CoreDataBundle(
    val accounts: List<AccountEntity>,
    val categories: List<CategoryEntity>,
    val transactions: List<TransactionEntity>,
    val budgets: List<BudgetEntity>,
    val recurring: List<RecurringRuleEntity>
)

private data class UdharAndGroupBundle(
    val udharContacts: List<UdharContactEntity>,
    val udharTransactions: List<UdharTransactionEntity>,
    val groups: List<ExpenseGroupEntity>,
    val groupMembers: List<GroupMemberEntity>,
    val groupExpenses: List<GroupExpenseEntity>,
    val groupSplits: List<GroupExpenseSplitEntity>
)

class RupeeFlowViewModel(application: Application) : AndroidViewModel(application) {

    val repository: FinanceRepository = FinanceRepository(
        db = RupeeFlowDatabase.getInstance(application),
        settingsDataStore = SettingsDataStore(application)
    )

    private val controls = MutableStateFlow(FilterControlState())

    private val coreDataFlow = combine(
        repository.accountsFlow,
        repository.categoriesFlow,
        repository.transactionsFlow,
        repository.budgetsFlow,
        repository.recurringRulesFlow
    ) { accounts, categories, transactions, budgets, recurring ->
        CoreDataBundle(accounts, categories, transactions, budgets, recurring)
    }

    private val udharGroupPart1 = combine(
        repository.udharContactsFlow,
        repository.udharTransactionsFlow,
        repository.expenseGroupsFlow
    ) { contacts, txs, groups -> Triple(contacts, txs, groups) }

    private val udharGroupPart2 = combine(
        repository.groupMembersFlow,
        repository.groupExpensesFlow,
        repository.groupExpenseSplitsFlow
    ) { members, expenses, splits -> Triple(members, expenses, splits) }

    private val udharAndGroupFlow = combine(udharGroupPart1, udharGroupPart2) { p1, p2 ->
        UdharAndGroupBundle(
            udharContacts = p1.first,
            udharTransactions = p1.second,
            groups = p1.third,
            groupMembers = p2.first,
            groupExpenses = p2.second,
            groupSplits = p2.third
        )
    }

    val uiState: StateFlow<RupeeFlowUiState> = combine(
        coreDataFlow,
        udharAndGroupFlow,
        repository.savingsGoalsFlow,
        repository.settingsFlow,
        controls
    ) { core, ug, goals, settings, ctrl ->
        buildUiState(core, ug, goals, settings, ctrl)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = RupeeFlowUiState(isLoading = true)
    )

    init {
        viewModelScope.launch {
            repository.ensureDefaultsSeeded()
            val generated = repository.processDueRecurringRules()
            if (generated > 0) {
                showStatus("Processed $generated due recurring transaction${if (generated > 1) "s" else ""}")
            }
        }
    }

    private fun buildUiState(
        core: CoreDataBundle,
        ug: UdharAndGroupBundle,
        goals: List<SavingsGoalEntity>,
        settings: UserSettings,
        ctrl: FilterControlState
    ): RupeeFlowUiState {
        val accounts = core.accounts
        val categories = core.categories
        val transactions = core.transactions
        val budgets = core.budgets
        val recurring = core.recurring

        val catMap = categories.associateBy { it.id }
        val accMap = accounts.associateBy { it.id }

        // 1. Account Summaries
        val accountSummaries = accounts.map { acc ->
            var balance = acc.openingBalance
            var inc = 0.0
            var exp = 0.0
            var count = 0
            transactions.forEach { tx ->
                when (tx.type) {
                    TransactionType.INCOME.name -> if (tx.accountId == acc.id) {
                        balance += tx.amount
                        inc += tx.amount
                        count++
                    }
                    TransactionType.EXPENSE.name -> if (tx.accountId == acc.id) {
                        balance -= tx.amount
                        exp += tx.amount
                        count++
                    }
                    TransactionType.TRANSFER.name -> {
                        if (tx.accountId == acc.id) {
                            balance -= tx.amount
                            count++
                        }
                        if (tx.toAccountId == acc.id) {
                            balance += tx.amount
                            count++
                        }
                    }
                }
            }
            AccountSummary(
                account = acc,
                currentBalance = balance,
                totalIncome = inc,
                totalExpense = exp,
                transactionCount = count
            )
        }

        val totalBalance = accountSummaries.sumOf { it.currentBalance }
        val availableBalance = accountSummaries
            .filter { it.account.type != AccountType.CREDIT_CARD.name }
            .sumOf { it.currentBalance }

        val totalIncomeAllTime = transactions
            .filter { it.type == TransactionType.INCOME.name }
            .sumOf { it.amount }
        val totalExpensesAllTime = transactions
            .filter { it.type == TransactionType.EXPENSE.name }
            .sumOf { it.amount }

        // 2. Date Period Transactions for Dashboard
        val (periodStart, periodEnd) = DateUtils.getDateRangeBounds(
            filter = ctrl.dashboardDateFilter,
            referenceMillis = ctrl.referenceMonthMillis,
            customStart = ctrl.dashboardCustomStartMillis,
            customEnd = ctrl.dashboardCustomEndMillis,
            fyStart = settings.financialYearStart
        )
        val periodTransactions = transactions.filter { it.dateMillis in periodStart..periodEnd }
        val periodIncome = periodTransactions.filter { it.type == TransactionType.INCOME.name }.sumOf { it.amount }
        val periodExpenses = periodTransactions.filter { it.type == TransactionType.EXPENSE.name }.sumOf { it.amount }

        // Monthly (selected reference month)
        val (monthStart, monthEnd) = DateUtils.getDateRangeBounds(
            filter = DateFilterRange.THIS_MONTH,
            referenceMillis = ctrl.referenceMonthMillis
        )
        val monthTxs = transactions.filter { it.dateMillis in monthStart..monthEnd }
        val monthlyIncome = monthTxs.filter { it.type == TransactionType.INCOME.name }.sumOf { it.amount }
        val monthlyExpenses = monthTxs.filter { it.type == TransactionType.EXPENSE.name }.sumOf { it.amount }

        // Today & Weekly
        val now = System.currentTimeMillis()
        val (todayStart, todayEnd) = DateUtils.getDateRangeBounds(DateFilterRange.TODAY, now)
        val todaysExpenses = transactions
            .filter { it.type == TransactionType.EXPENSE.name && it.dateMillis in todayStart..todayEnd }
            .sumOf { it.amount }
        val todaysIncome = transactions
            .filter { it.type == TransactionType.INCOME.name && it.dateMillis in todayStart..todayEnd }
            .sumOf { it.amount }

        val calYesterday = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }
        val (yStart, yEnd) = DateUtils.getDateRangeBounds(DateFilterRange.TODAY, calYesterday.timeInMillis)
        val yesterdaysExpenses = transactions
            .filter { it.type == TransactionType.EXPENSE.name && it.dateMillis in yStart..yEnd }
            .sumOf { it.amount }

        val todayDeltaPercent = when {
            yesterdaysExpenses > 0.0 -> (((todaysExpenses - yesterdaysExpenses) / yesterdaysExpenses) * 100.0).roundToInt()
            else -> 0
        }

        val (weekStart, weekEnd) = DateUtils.getDateRangeBounds(DateFilterRange.THIS_WEEK, now)
        val weeklyExpenses = transactions
            .filter { it.type == TransactionType.EXPENSE.name && it.dateMillis in weekStart..weekEnd }
            .sumOf { it.amount }

        val monthlySavings = monthlyIncome - monthlyExpenses
        val monthlySavingsRate = if (monthlyIncome > 0.0) {
            ((monthlySavings / monthlyIncome) * 100.0).toFloat()
        } else 0f

        // 3. Budgets Progress
        val budgetProgressList = budgets.map { budget ->
            val (bStart, bEnd) = when (BudgetPeriod.entries.firstOrNull { it.name == budget.periodType } ?: BudgetPeriod.MONTHLY) {
                BudgetPeriod.MONTHLY -> DateUtils.getDateRangeBounds(DateFilterRange.THIS_MONTH, ctrl.referenceMonthMillis)
                BudgetPeriod.WEEKLY -> DateUtils.getDateRangeBounds(DateFilterRange.THIS_WEEK, now)
                BudgetPeriod.CUSTOM -> (budget.customStartMillis ?: monthStart) to (budget.customEndMillis ?: monthEnd)
            }
            val spent = transactions
                .filter { tx ->
                    tx.type == TransactionType.EXPENSE.name &&
                        tx.dateMillis in bStart..bEnd &&
                        (budget.categoryId == null || tx.categoryId == budget.categoryId)
                }
                .sumOf { it.amount }
            val remaining = (budget.amountLimit - spent)
            val pct = if (budget.amountLimit > 0.0) ((spent / budget.amountLimit) * 100.0).toFloat() else 0f
            val level = when {
                pct >= 100f -> BudgetAlertLevel.EXCEEDED
                pct >= 90f -> BudgetAlertLevel.CRITICAL
                pct >= 75f -> BudgetAlertLevel.WARNING
                pct >= 50f -> BudgetAlertLevel.HALFWAY
                else -> BudgetAlertLevel.ON_TRACK
            }
            val catName = budget.categoryId?.let { catMap[it]?.name } ?: "Overall Budget"
            BudgetProgressItem(
                budget = budget,
                categoryName = catName,
                spent = spent,
                remaining = remaining,
                utilizationPercent = pct,
                alertLevel = level
            )
        }

        val overallBudget = budgetProgressList.firstOrNull {
            it.budget.categoryId == null && it.budget.periodType == BudgetPeriod.MONTHLY.name
        } ?: budgetProgressList.firstOrNull { it.budget.categoryId == null }

        val overallBudgetLimit = overallBudget?.budget?.amountLimit
            ?: budgetProgressList.filter { it.budget.periodType == BudgetPeriod.MONTHLY.name }.sumOf { it.budget.amountLimit }
        val overallBudgetSpent = overallBudget?.spent ?: monthlyExpenses
        val overallBudgetRemaining = (overallBudgetLimit - overallBudgetSpent)
        val overallUtilPct = if (overallBudgetLimit > 0.0) {
            ((overallBudgetSpent / overallBudgetLimit) * 100.0).toFloat()
        } else 0f

        val heroStatus = when {
            overallBudgetLimit <= 0.0 -> BudgetAlertLevel.ON_TRACK
            overallUtilPct >= 100f -> BudgetAlertLevel.EXCEEDED
            overallUtilPct >= 90f -> BudgetAlertLevel.CRITICAL
            overallUtilPct >= 75f -> BudgetAlertLevel.WARNING
            else -> BudgetAlertLevel.ON_TRACK
        }

        val daysLeft = DateUtils.daysRemainingInMonth(ctrl.referenceMonthMillis)
        val smartDailyCap = when {
            settings.smartDailyCapOverride > 0.0 -> settings.smartDailyCapOverride
            overallBudgetLimit > 0.0 -> (overallBudgetRemaining.coerceAtLeast(0.0) / daysLeft)
            else -> 0.0
        }

        // 4. Category Breakdown
        val expenseBreakdown = computeCategoryBreakdown(
            periodTransactions.filter { it.type == TransactionType.EXPENSE.name },
            catMap
        )
        val incomeBreakdown = computeCategoryBreakdown(
            periodTransactions.filter { it.type == TransactionType.INCOME.name },
            catMap
        )
        val topCategory = expenseBreakdown.firstOrNull()

        // 5. 6-Month Financial Trend
        val monthlyTrend = buildMonthlyTrend(transactions, ctrl.referenceMonthMillis)

        // 6. Recurring Rules Status
        val startToday = DateUtils.startOfDay(now)
        val recurringStatus = recurring.map { rule ->
            val diffDays = ((DateUtils.startOfDay(rule.nextDueDateMillis) - startToday) / 86_400_000L).toInt()
            RecurringStatusItem(
                rule = rule,
                categoryName = rule.categoryId?.let { catMap[it]?.name } ?: rule.type,
                accountName = accMap[rule.accountId]?.name ?: "Account",
                isOverdue = rule.isActive && diffDays < 0,
                daysUntilDue = diffDays
            )
        }

        // 7. Savings Goals Progress
        val goalProgress = goals.map { goal ->
            val rem = (goal.targetAmount - goal.currentAmount).coerceAtLeast(0.0)
            val pct = if (goal.targetAmount > 0.0) {
                ((goal.currentAmount / goal.targetAmount) * 100.0).toFloat().coerceIn(0f, 100f)
            } else 0f
            SavingsGoalProgress(goal, rem, pct)
        }

        // 8. Udhar Khata & Group Summaries
        val udharContactSummaries = UdharAndGroupCalculator.computeContactSummaries(
            contacts = ug.udharContacts,
            transactions = ug.udharTransactions
        )
        val udharOverall = UdharAndGroupCalculator.computeOverallUdharSummary(udharContactSummaries)
        val groupSummaries = UdharAndGroupCalculator.computeGroupSummaries(
            groups = ug.groups,
            allMembers = ug.groupMembers,
            allExpenses = ug.groupExpenses,
            allSplits = ug.groupSplits
        )

        // 9. Notifications
        val notifications = buildNotifications(
            budgets = budgetProgressList,
            recurring = recurringStatus,
            goals = goalProgress,
            currency = settings.currency
        )

        val dashboardMetrics = DashboardMetrics(
            totalBalance = totalBalance,
            availableBalance = availableBalance,
            totalIncomeAllTime = totalIncomeAllTime,
            totalExpensesAllTime = totalExpensesAllTime,
            periodIncome = periodIncome,
            periodExpenses = periodExpenses,
            monthlyIncome = monthlyIncome,
            monthlyExpenses = monthlyExpenses,
            todaysExpenses = todaysExpenses,
            todaysIncome = todaysIncome,
            todayDeltaPercent = todayDeltaPercent,
            weeklyExpenses = weeklyExpenses,
            monthlySavings = monthlySavings,
            monthlySavingsRatePercent = monthlySavingsRate,
            overallBudgetLimit = overallBudgetLimit,
            overallBudgetSpent = overallBudgetSpent,
            overallBudgetRemaining = overallBudgetRemaining,
            budgetUtilizationPercent = overallUtilPct,
            budgetStatus = heroStatus,
            daysRemainingInMonth = daysLeft,
            smartDailyCap = smartDailyCap,
            topCategoryName = topCategory?.categoryName ?: "No Expenses",
            topCategoryAmount = topCategory?.amount ?: 0.0
        )

        return RupeeFlowUiState(
            isLoading = false,
            settings = settings,
            selectedReferenceMonthMillis = ctrl.referenceMonthMillis,
            dashboardDateFilter = ctrl.dashboardDateFilter,
            dashboardCustomStartMillis = ctrl.dashboardCustomStartMillis,
            dashboardCustomEndMillis = ctrl.dashboardCustomEndMillis,
            dashboard = dashboardMetrics,
            accounts = accountSummaries,
            categories = categories,
            allTransactions = transactions,
            periodTransactions = periodTransactions,
            categoryBreakdown = expenseBreakdown,
            incomeCategoryBreakdown = incomeBreakdown,
            monthlyTrend = monthlyTrend,
            budgets = budgetProgressList,
            recurringRules = recurringStatus,
            savingsGoals = goalProgress,
            udharSummary = udharOverall,
            udharContacts = udharContactSummaries,
            udharTransactions = ug.udharTransactions,
            groups = groupSummaries,
            notifications = notifications,
            ledgerFilter = ctrl.ledgerFilter,
            statusMessage = ctrl.statusMessage
        )
    }

    private fun computeCategoryBreakdown(
        txs: List<TransactionEntity>,
        catMap: Map<Long, CategoryEntity>
    ): List<CategoryBreakdownItem> {
        val total = txs.sumOf { it.amount }
        if (total <= 0.0) return emptyList()
        return txs.groupBy { it.categoryId }
            .map { (catId, list) ->
                val cat = catId?.let { catMap[it] }
                val sum = list.sumOf { it.amount }
                CategoryBreakdownItem(
                    categoryId = catId,
                    categoryName = cat?.name ?: "Other",
                    iconName = cat?.iconName ?: "Category",
                    colorHex = cat?.colorHex ?: 0xFF006B3E,
                    amount = sum,
                    percentage = ((sum / total) * 100.0).toFloat(),
                    transactionCount = list.size
                )
            }
            .sortedByDescending { it.amount }
    }

    private fun buildMonthlyTrend(
        transactions: List<TransactionEntity>,
        referenceMillis: Long
    ): List<MonthlyTrendPoint> {
        val cal = Calendar.getInstance().apply {
            timeInMillis = referenceMillis
            set(Calendar.DAY_OF_MONTH, 1)
            add(Calendar.MONTH, -5)
        }
        val points = mutableListOf<MonthlyTrendPoint>()
        repeat(6) {
            val mKey = DateUtils.formatMonthKey(cal.timeInMillis)
            val mLabel = DateUtils.formatShortMonth(cal.timeInMillis)
            val monthTxs = transactions.filter { DateUtils.formatMonthKey(it.dateMillis) == mKey }
            val inc = monthTxs.filter { it.type == TransactionType.INCOME.name }.sumOf { it.amount }
            val exp = monthTxs.filter { it.type == TransactionType.EXPENSE.name }.sumOf { it.amount }
            points += MonthlyTrendPoint(
                monthLabel = mLabel,
                monthKey = mKey,
                income = inc,
                expense = exp,
                savings = inc - exp
            )
            cal.add(Calendar.MONTH, 1)
        }
        return points
    }

    private fun buildNotifications(
        budgets: List<BudgetProgressItem>,
        recurring: List<RecurringStatusItem>,
        goals: List<SavingsGoalProgress>,
        currency: CurrencyOption
    ): List<AppNotification> {
        val list = mutableListOf<AppNotification>()

        budgets.forEach { bp ->
            when (bp.alertLevel) {
                BudgetAlertLevel.EXCEEDED -> list += AppNotification(
                    id = "budget_100_${bp.budget.id}",
                    title = "${bp.budget.name} Exceeded (100%+)",
                    message = "Spent ${CurrencyFormatter.format(bp.spent, currency)} against ${CurrencyFormatter.format(bp.budget.amountLimit, currency)} limit.",
                    severity = NotificationSeverity.CRITICAL,
                    categoryTag = "Budget"
                )
                BudgetAlertLevel.CRITICAL -> list += AppNotification(
                    id = "budget_90_${bp.budget.id}",
                    title = "${bp.budget.name} at ${bp.utilizationPercent.roundToInt()}%",
                    message = "Only ${CurrencyFormatter.format(bp.remaining.coerceAtLeast(0.0), currency)} left in this budget.",
                    severity = NotificationSeverity.CRITICAL,
                    categoryTag = "Budget"
                )
                BudgetAlertLevel.WARNING -> list += AppNotification(
                    id = "budget_75_${bp.budget.id}",
                    title = "${bp.budget.name} Reached 75%",
                    message = "Spent ${CurrencyFormatter.format(bp.spent, currency)} of ${CurrencyFormatter.format(bp.budget.amountLimit, currency)}.",
                    severity = NotificationSeverity.WARNING,
                    categoryTag = "Budget"
                )
                BudgetAlertLevel.HALFWAY -> list += AppNotification(
                    id = "budget_50_${bp.budget.id}",
                    title = "${bp.budget.name} Passed 50%",
                    message = "${CurrencyFormatter.format(bp.remaining, currency)} remaining for this period.",
                    severity = NotificationSeverity.INFO,
                    categoryTag = "Budget"
                )
                BudgetAlertLevel.ON_TRACK -> Unit
            }
        }

        recurring.filter { it.rule.isActive }.forEach { item ->
            when {
                item.isOverdue -> list += AppNotification(
                    id = "rec_overdue_${item.rule.id}",
                    title = "Overdue: ${item.rule.title}",
                    message = "${CurrencyFormatter.format(item.rule.amount, currency)} was due ${-item.daysUntilDue} day(s) ago.",
                    severity = NotificationSeverity.CRITICAL,
                    categoryTag = "Overdue"
                )
                item.daysUntilDue in 0..7 -> list += AppNotification(
                    id = "rec_upcoming_${item.rule.id}",
                    title = "Upcoming: ${item.rule.title}",
                    message = "${CurrencyFormatter.format(item.rule.amount, currency)} due ${if (item.daysUntilDue == 0) "today" else "in ${item.daysUntilDue} day(s)"}.",
                    severity = NotificationSeverity.WARNING,
                    categoryTag = "Upcoming Bill"
                )
            }
        }

        goals.forEach { gp ->
            when {
                gp.goal.isCompleted || gp.progressPercent >= 100f -> list += AppNotification(
                    id = "goal_done_${gp.goal.id}",
                    title = "Goal Achieved: ${gp.goal.name}",
                    message = "Target ${CurrencyFormatter.format(gp.goal.targetAmount, currency)} reached!",
                    severity = NotificationSeverity.SUCCESS,
                    categoryTag = "Goal"
                )
                gp.progressPercent >= 75f -> list += AppNotification(
                    id = "goal_near_${gp.goal.id}",
                    title = "${gp.goal.name} is ${gp.progressPercent.roundToInt()}% funded",
                    message = "Just ${CurrencyFormatter.format(gp.remainingAmount, currency)} more to reach your goal.",
                    severity = NotificationSeverity.INFO,
                    categoryTag = "Goal"
                )
            }
        }
        return list
    }

    // --- Filtered Ledger Query Helper ---
    fun getFilteredTransactions(state: RupeeFlowUiState): List<TransactionEntity> {
        val f = state.ledgerFilter
        val catMap = state.categoryMap
        val accMap = state.accountMap
        val (start, end) = DateUtils.getDateRangeBounds(
            filter = f.dateRange,
            referenceMillis = state.selectedReferenceMonthMillis,
            customStart = f.customStartMillis,
            customEnd = f.customEndMillis,
            fyStart = state.settings.financialYearStart
        )
        val q = f.searchQuery.trim().lowercase(Locale.getDefault())

        val filtered = state.allTransactions.filter { tx ->
            if (tx.dateMillis !in start..end) return@filter false
            if (f.typeFilter == TransactionType.EXPENSE.name && tx.type != TransactionType.EXPENSE.name) return@filter false
            if (f.typeFilter == TransactionType.INCOME.name && tx.type != TransactionType.INCOME.name) return@filter false
            if (f.typeFilter == "RECURRING" && tx.recurringRuleId == null) return@filter false
            if (f.categoryId != null && tx.categoryId != f.categoryId) return@filter false
            if (f.accountId != null && tx.accountId != f.accountId && tx.toAccountId != f.accountId) return@filter false
            if (f.paymentMethod != null && tx.paymentMethod != f.paymentMethod) return@filter false
            if (q.isNotEmpty()) {
                val catName = tx.categoryId?.let { catMap[it]?.name } ?: ""
                val accName = accMap[tx.accountId]?.name ?: ""
                val dateStr = DateUtils.formatDate(tx.dateMillis, state.settings.dateFormat.pattern)
                val amtStr = String.format(Locale.US, "%.2f", tx.amount)
                val matched = tx.title.lowercase(Locale.getDefault()).contains(q) ||
                    catName.lowercase(Locale.getDefault()).contains(q) ||
                    accName.lowercase(Locale.getDefault()).contains(q) ||
                    tx.notes.lowercase(Locale.getDefault()).contains(q) ||
                    tx.tags.lowercase(Locale.getDefault()).contains(q) ||
                    tx.source.lowercase(Locale.getDefault()).contains(q) ||
                    amtStr.contains(q) ||
                    tx.amount.toLong().toString().contains(q) ||
                    dateStr.lowercase(Locale.getDefault()).contains(q)
                if (!matched) return@filter false
            }
            true
        }

        return when (f.sortOption) {
            SortOption.DATE_DESC -> filtered.sortedWith(compareByDescending<TransactionEntity> { it.dateMillis }.thenByDescending { it.id })
            SortOption.DATE_ASC -> filtered.sortedWith(compareBy<TransactionEntity> { it.dateMillis }.thenBy { it.id })
            SortOption.AMOUNT_DESC -> filtered.sortedByDescending { it.amount }
            SortOption.AMOUNT_ASC -> filtered.sortedBy { it.amount }
        }
    }

    // --- User Intents ---
    fun setDashboardDateFilter(range: DateFilterRange, customStart: Long? = null, customEnd: Long? = null) {
        controls.update {
            it.copy(
                dashboardDateFilter = range,
                dashboardCustomStartMillis = customStart ?: it.dashboardCustomStartMillis,
                dashboardCustomEndMillis = customEnd ?: it.dashboardCustomEndMillis
            )
        }
    }

    fun shiftReferenceMonth(deltaMonths: Int) {
        controls.update {
            it.copy(
                referenceMonthMillis = DateUtils.shiftMonth(it.referenceMonthMillis, deltaMonths),
                dashboardDateFilter = DateFilterRange.THIS_MONTH
            )
        }
    }

    fun updateLedgerFilter(transform: (LedgerFilterState) -> LedgerFilterState) {
        controls.update { it.copy(ledgerFilter = transform(it.ledgerFilter)) }
    }

    fun clearStatusMessage() {
        controls.update { it.copy(statusMessage = null) }
    }

    fun showStatus(msg: String) {
        controls.update { it.copy(statusMessage = msg) }
    }

    fun saveTransaction(tx: TransactionEntity, alsoCreateRecurring: RecurringRuleEntity? = null) {
        viewModelScope.launch {
            runCatching {
                repository.saveTransaction(tx)
                if (alsoCreateRecurring != null) {
                    repository.saveRecurringRule(alsoCreateRecurring)
                }
            }.onSuccess {
                val action = if (tx.id == 0L) "Saved" else "Updated"
                showStatus("$action ${tx.type.lowercase(Locale.getDefault()).replaceFirstChar { it.uppercase() }}")
            }.onFailure {
                showStatus(it.message ?: "Unable to save transaction")
            }
        }
    }

    fun duplicateTransaction(tx: TransactionEntity) {
        viewModelScope.launch {
            runCatching { repository.duplicateTransaction(tx) }
                .onSuccess { showStatus("Duplicated \"${tx.title}\"") }
                .onFailure { showStatus("Failed to duplicate transaction") }
        }
    }

    fun deleteTransaction(id: Long) {
        viewModelScope.launch {
            repository.deleteTransaction(id)
            showStatus("Transaction deleted & totals recalculated")
        }
    }

    fun saveAccount(account: AccountEntity) {
        viewModelScope.launch {
            runCatching { repository.saveAccount(account) }
                .onSuccess { showStatus(if (account.id == 0L) "Account added" else "Account updated") }
                .onFailure { showStatus(it.message ?: "Invalid account") }
        }
    }

    fun deleteAccount(id: Long) {
        viewModelScope.launch {
            repository.deleteAccount(id, deleteAssociatedTransactions = true)
            showStatus("Account deleted")
        }
    }

    fun saveCategory(category: CategoryEntity) {
        viewModelScope.launch {
            runCatching { repository.saveCategory(category) }
                .onSuccess { showStatus(if (category.id == 0L) "Category added" else "Category updated") }
                .onFailure { showStatus(it.message ?: "Invalid category") }
        }
    }

    fun deleteCategory(id: Long) {
        viewModelScope.launch {
            repository.deleteCategory(id)
            showStatus("Category deleted")
        }
    }

    fun saveBudget(budget: BudgetEntity) {
        viewModelScope.launch {
            runCatching { repository.saveBudget(budget) }
                .onSuccess { showStatus(if (budget.id == 0L) "Budget saved" else "Budget updated") }
                .onFailure { showStatus(it.message ?: "Invalid budget") }
        }
    }

    fun deleteBudget(id: Long) {
        viewModelScope.launch {
            repository.deleteBudget(id)
            showStatus("Budget removed")
        }
    }

    fun saveRecurringRule(rule: RecurringRuleEntity) {
        viewModelScope.launch {
            runCatching { repository.saveRecurringRule(rule) }
                .onSuccess { showStatus("Recurring schedule saved") }
                .onFailure { showStatus(it.message ?: "Invalid recurring rule") }
        }
    }

    fun toggleRecurringRule(rule: RecurringRuleEntity) {
        viewModelScope.launch {
            repository.saveRecurringRule(rule.copy(isActive = !rule.isActive))
            showStatus(if (!rule.isActive) "Recurring schedule resumed" else "Recurring schedule paused")
        }
    }

    fun processSingleRecurringNow(rule: RecurringRuleEntity) {
        viewModelScope.launch {
            val created = repository.executeSingleRecurringRuleNow(rule)
            showStatus(if (created) "Recorded \"${rule.title}\" and advanced schedule" else "Already recorded for this period")
        }
    }

    fun processAllDueRecurring() {
        viewModelScope.launch {
            val count = repository.processDueRecurringRules()
            showStatus(if (count > 0) "Generated $count due transaction(s)" else "All recurring items are up to date")
        }
    }

    fun deleteRecurringRule(id: Long) {
        viewModelScope.launch {
            repository.deleteRecurringRule(id)
            showStatus("Recurring schedule deleted")
        }
    }

    fun saveSavingsGoal(goal: SavingsGoalEntity) {
        viewModelScope.launch {
            runCatching { repository.saveSavingsGoal(goal) }
                .onSuccess { showStatus(if (goal.id == 0L) "Savings goal created" else "Goal updated") }
                .onFailure { showStatus(it.message ?: "Invalid goal") }
        }
    }

    fun contributeToGoal(goal: SavingsGoalEntity, amount: Double) {
        viewModelScope.launch {
            repository.contributeToGoal(goal, amount)
            showStatus("Updated progress for ${goal.name}")
        }
    }

    fun deleteSavingsGoal(id: Long) {
        viewModelScope.launch {
            repository.deleteSavingsGoal(id)
            showStatus("Savings goal deleted")
        }
    }

    // ==================== UDHAR KHATA INTENTS ====================

    fun saveUdharContact(contact: UdharContactEntity, onSaved: ((Long) -> Unit)? = null) {
        viewModelScope.launch {
            runCatching { repository.saveUdharContact(contact) }
                .onSuccess { id ->
                    showStatus(if (contact.id == 0L) "Contact \"${contact.name}\" added" else "Contact updated")
                    onSaved?.invoke(id)
                }
                .onFailure { showStatus(it.message ?: "Invalid contact") }
        }
    }

    fun deleteUdharContact(contactId: Long) {
        viewModelScope.launch {
            repository.deleteUdharContact(contactId)
            showStatus("Contact and Udhar history deleted")
        }
    }

    fun saveUdharTransaction(tx: UdharTransactionEntity) {
        viewModelScope.launch {
            runCatching { repository.saveUdharTransaction(tx) }
                .onSuccess {
                    showStatus(if (tx.id == 0L) "Udhar entry saved" else "Udhar entry updated & balance recalculated")
                }
                .onFailure { showStatus(it.message ?: "Unable to save Udhar entry") }
        }
    }

    fun deleteUdharTransaction(txId: Long) {
        viewModelScope.launch {
            repository.deleteUdharTransaction(txId)
            showStatus("Udhar entry deleted & balance recalculated")
        }
    }

    fun markUdharContactSettled(contactId: Long, netBalance: Double) {
        viewModelScope.launch {
            repository.settleUdharContactBalance(contactId, netBalance)
            showStatus("Account marked as Settled")
        }
    }

    // ==================== GROUP EXPENSE INTENTS ====================

    fun saveGroup(group: ExpenseGroupEntity, members: List<GroupMemberEntity>, onSaved: ((Long) -> Unit)? = null) {
        viewModelScope.launch {
            runCatching { repository.saveGroupWithMembers(group, members) }
                .onSuccess { id ->
                    showStatus(if (group.id == 0L) "Group \"${group.name}\" created" else "Group updated")
                    onSaved?.invoke(id)
                }
                .onFailure { showStatus(it.message ?: "Unable to save group") }
        }
    }

    fun addGroupMember(member: GroupMemberEntity) {
        viewModelScope.launch {
            runCatching { repository.addGroupMember(member) }
                .onSuccess { showStatus("Added ${member.name} to group") }
                .onFailure { showStatus(it.message ?: "Unable to add member") }
        }
    }

    fun deleteGroupMember(memberId: Long) {
        viewModelScope.launch {
            repository.deleteGroupMember(memberId)
            showStatus("Member removed from group")
        }
    }

    fun deleteGroup(groupId: Long) {
        viewModelScope.launch {
            repository.deleteGroup(groupId)
            showStatus("Group deleted")
        }
    }

    fun saveGroupExpense(expense: GroupExpenseEntity, splits: List<GroupExpenseSplitEntity>) {
        viewModelScope.launch {
            runCatching { repository.saveGroupExpenseWithSplits(expense, splits) }
                .onSuccess {
                    val label = if (expense.isSettlement) "Settlement recorded" else if (expense.id == 0L) "Group expense added" else "Group expense updated"
                    showStatus(label)
                }
                .onFailure { showStatus(it.message ?: "Unable to save group expense") }
        }
    }

    fun deleteGroupExpense(expenseId: Long) {
        viewModelScope.launch {
            repository.deleteGroupExpense(expenseId)
            showStatus("Group expense deleted & balances recalculated")
        }
    }

    // --- Settings & Backup ---
    fun toggleTheme() {
        viewModelScope.launch {
            repository.setDarkTheme(!uiState.value.settings.darkTheme)
        }
    }

    fun setDarkTheme(dark: Boolean) {
        viewModelScope.launch { repository.setDarkTheme(dark) }
    }

    fun updateProfile(name: String, email: String, appTitle: String) {
        viewModelScope.launch {
            repository.updateProfile(name, email, appTitle)
            showStatus("Profile settings saved")
        }
    }

    fun updateCurrency(currency: CurrencyOption) {
        viewModelScope.launch {
            repository.updateCurrency(currency)
            showStatus("Currency set to ${currency.displayName}")
        }
    }

    fun updateDateFormat(format: DateFormatOption) {
        viewModelScope.launch {
            repository.updateDateFormat(format)
            showStatus("Date format updated")
        }
    }

    fun updateFinancialYear(fy: FinancialYearStart) {
        viewModelScope.launch {
            repository.updateFinancialYear(fy)
            showStatus("Financial year updated")
        }
    }

    fun setDailyCapOverride(cap: Double) {
        viewModelScope.launch {
            repository.setDailyCapOverride(cap)
            showStatus("Smart daily cap updated")
        }
    }

    suspend fun exportBackupJson(): String = repository.exportFullBackupJson()

    fun restoreBackupJson(json: String) {
        viewModelScope.launch {
            repository.restoreFromBackupJson(json)
                .onSuccess { count -> showStatus("Backup restored ($count records)") }
                .onFailure { err -> showStatus("Restore failed: ${err.message}") }
        }
    }

    fun resetAllData() {
        viewModelScope.launch {
            repository.resetAllData()
            showStatus("All application data has been reset")
        }
    }
}
