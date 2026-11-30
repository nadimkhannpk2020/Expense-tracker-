package com.example.viewmodel

import com.example.data.local.AccountEntity
import com.example.data.local.BudgetEntity
import com.example.data.local.CategoryEntity
import com.example.data.local.RecurringRuleEntity
import com.example.data.local.SavingsGoalEntity
import com.example.data.local.TransactionEntity
import com.example.data.local.UdharTransactionEntity
import com.example.data.model.DateFilterRange
import com.example.data.model.SortOption
import com.example.data.preferences.UserSettings
import com.example.util.GroupSummary
import com.example.util.UdharContactSummary
import com.example.util.UdharOverallSummary

data class AccountSummary(
    val account: AccountEntity,
    val currentBalance: Double,
    val totalIncome: Double,
    val totalExpense: Double,
    val transactionCount: Int
)

data class CategoryBreakdownItem(
    val categoryId: Long?,
    val categoryName: String,
    val iconName: String,
    val colorHex: Long,
    val amount: Double,
    val percentage: Float,
    val transactionCount: Int
)

enum class BudgetAlertLevel(val label: String, val thresholdPercent: Int) {
    ON_TRACK("ON TRACK", 0),
    HALFWAY("50% USED", 50),
    WARNING("75% ALERT", 75),
    CRITICAL("90% ALERT", 90),
    EXCEEDED("OVER LIMIT", 100)
}

data class BudgetProgressItem(
    val budget: BudgetEntity,
    val categoryName: String,
    val spent: Double,
    val remaining: Double,
    val utilizationPercent: Float,
    val alertLevel: BudgetAlertLevel
)

data class RecurringStatusItem(
    val rule: RecurringRuleEntity,
    val categoryName: String,
    val accountName: String,
    val isOverdue: Boolean,
    val daysUntilDue: Int
)

data class SavingsGoalProgress(
    val goal: SavingsGoalEntity,
    val remainingAmount: Double,
    val progressPercent: Float
)

data class MonthlyTrendPoint(
    val monthLabel: String,
    val monthKey: String,
    val income: Double,
    val expense: Double,
    val savings: Double
)

enum class NotificationSeverity { INFO, WARNING, CRITICAL, SUCCESS }

data class AppNotification(
    val id: String,
    val title: String,
    val message: String,
    val severity: NotificationSeverity,
    val categoryTag: String
)

data class LedgerFilterState(
    val searchQuery: String = "",
    val typeFilter: String? = null, // null = All, EXPENSE, INCOME, UDHAR, GROUP, RECURRING
    val categoryId: Long? = null,
    val accountId: Long? = null,
    val paymentMethod: String? = null,
    val dateRange: DateFilterRange = DateFilterRange.THIS_MONTH,
    val customStartMillis: Long? = null,
    val customEndMillis: Long? = null,
    val sortOption: SortOption = SortOption.DATE_DESC
)

data class DashboardMetrics(
    val totalBalance: Double = 0.0,
    val availableBalance: Double = 0.0,
    val totalIncomeAllTime: Double = 0.0,
    val totalExpensesAllTime: Double = 0.0,
    val periodIncome: Double = 0.0,
    val periodExpenses: Double = 0.0,
    val monthlyIncome: Double = 0.0,
    val monthlyExpenses: Double = 0.0,
    val todaysExpenses: Double = 0.0,
    val todaysIncome: Double = 0.0,
    val todayDeltaPercent: Int = 0,
    val weeklyExpenses: Double = 0.0,
    val monthlySavings: Double = 0.0,
    val monthlySavingsRatePercent: Float = 0f,
    val overallBudgetLimit: Double = 0.0,
    val overallBudgetSpent: Double = 0.0,
    val overallBudgetRemaining: Double = 0.0,
    val budgetUtilizationPercent: Float = 0f,
    val budgetStatus: BudgetAlertLevel = BudgetAlertLevel.ON_TRACK,
    val daysRemainingInMonth: Int = 1,
    val smartDailyCap: Double = 0.0,
    val topCategoryName: String = "None",
    val topCategoryAmount: Double = 0.0
)

data class RupeeFlowUiState(
    val isLoading: Boolean = true,
    val settings: UserSettings = UserSettings(),
    val selectedReferenceMonthMillis: Long = System.currentTimeMillis(),
    val dashboardDateFilter: DateFilterRange = DateFilterRange.THIS_MONTH,
    val dashboardCustomStartMillis: Long? = null,
    val dashboardCustomEndMillis: Long? = null,
    val dashboard: DashboardMetrics = DashboardMetrics(),
    val accounts: List<AccountSummary> = emptyList(),
    val categories: List<CategoryEntity> = emptyList(),
    val allTransactions: List<TransactionEntity> = emptyList(),
    val periodTransactions: List<TransactionEntity> = emptyList(),
    val categoryBreakdown: List<CategoryBreakdownItem> = emptyList(),
    val incomeCategoryBreakdown: List<CategoryBreakdownItem> = emptyList(),
    val monthlyTrend: List<MonthlyTrendPoint> = emptyList(),
    val budgets: List<BudgetProgressItem> = emptyList(),
    val recurringRules: List<RecurringStatusItem> = emptyList(),
    val savingsGoals: List<SavingsGoalProgress> = emptyList(),
    val udharSummary: UdharOverallSummary = UdharOverallSummary(),
    val udharContacts: List<UdharContactSummary> = emptyList(),
    val udharTransactions: List<UdharTransactionEntity> = emptyList(),
    val groups: List<GroupSummary> = emptyList(),
    val notifications: List<AppNotification> = emptyList(),
    val ledgerFilter: LedgerFilterState = LedgerFilterState(),
    val statusMessage: String? = null
) {
    val categoryMap: Map<Long, CategoryEntity>
        get() = categories.associateBy { it.id }

    val accountMap: Map<Long, AccountEntity>
        get() = accounts.associate { it.account.id to it.account }

    val expenseCategories: List<CategoryEntity>
        get() = categories.filter { it.type == "EXPENSE" }

    val incomeCategories: List<CategoryEntity>
        get() = categories.filter { it.type == "INCOME" }
}
