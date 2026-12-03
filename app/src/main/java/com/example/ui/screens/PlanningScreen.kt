package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.activity.compose.BackHandler
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.TrackChanges
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.AccountEntity
import com.example.data.local.BudgetEntity
import com.example.data.local.RecurringRuleEntity
import com.example.data.local.SavingsGoalEntity
import com.example.data.model.AccountType
import com.example.data.model.TransactionType
import com.example.ui.components.AdMobBannerSection
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.RupeeFlowCard
import com.example.ui.components.RupeeFlowSegmentedTabs
import com.example.ui.components.SegmentTabItem
import com.example.ui.components.StatusPillBadge
import com.example.ui.components.accountIconFor
import com.example.ui.theme.RupeeFlowThemeTokens
import com.example.util.AdMobConfig
import com.example.util.CurrencyFormatter
import com.example.util.DateUtils
import com.example.viewmodel.AccountSummary
import com.example.viewmodel.BudgetAlertLevel
import com.example.viewmodel.RupeeFlowUiState
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun PlanningScreen(
    state: RupeeFlowUiState,
    initialTab: String = "accounts",
    onBack: (() -> Unit)? = null,
    onSaveAccount: (AccountEntity) -> Unit,
    onDeleteAccount: (Long) -> Unit,
    onViewAccountHistory: (Long) -> Unit,
    onSaveBudget: (BudgetEntity) -> Unit,
    onDeleteBudget: (Long) -> Unit,
    onSaveRecurring: (RecurringRuleEntity) -> Unit,
    onToggleRecurring: (RecurringRuleEntity) -> Unit,
    onProcessSingleRecurring: (RecurringRuleEntity) -> Unit,
    onProcessAllDueRecurring: () -> Unit,
    onDeleteRecurring: (Long) -> Unit,
    onSaveGoal: (SavingsGoalEntity) -> Unit,
    onContributeGoal: (SavingsGoalEntity, Double) -> Unit,
    onDeleteGoal: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    if (onBack != null) {
        BackHandler { onBack() }
    }

    val tokens = RupeeFlowThemeTokens.colors
    val currency = state.settings.currency

    var activeTab by remember(initialTab) { mutableStateOf(initialTab) }
    var editingAccount by remember { mutableStateOf<AccountEntity?>(null) }
    var showAccountDialog by remember { mutableStateOf(false) }
    var deletingAccount by remember { mutableStateOf<AccountSummary?>(null) }

    var editingBudget by remember { mutableStateOf<BudgetEntity?>(null) }
    var showBudgetDialog by remember { mutableStateOf(false) }
    var deletingBudget by remember { mutableStateOf<BudgetEntity?>(null) }

    var editingRecurring by remember { mutableStateOf<RecurringRuleEntity?>(null) }
    var showRecurringDialog by remember { mutableStateOf(false) }
    var deletingRecurring by remember { mutableStateOf<RecurringRuleEntity?>(null) }

    var editingGoal by remember { mutableStateOf<SavingsGoalEntity?>(null) }
    var showGoalDialog by remember { mutableStateOf(false) }
    var contributingGoal by remember { mutableStateOf<SavingsGoalEntity?>(null) }
    var deletingGoal by remember { mutableStateOf<SavingsGoalEntity?>(null) }

    val screenTitle = when (activeTab) {
        "accounts" -> "Payment Accounts"
        "budgets" -> "Budget Settings"
        "recurring" -> "Repeats (Recurring)"
        else -> "Savings Goals"
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(tokens.canvas)
    ) {
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (onBack != null) {
                    Surface(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .clickable { onBack() }
                            .testTag("planning_back_button"),
                        shape = CircleShape,
                        color = tokens.pill
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", modifier = Modifier.size(20.dp))
                        }
                    }
                }
                Text(
                    text = screenTitle,
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
        }

        item {
            RupeeFlowSegmentedTabs(
                items = listOf(
                    SegmentTabItem("accounts", "Accounts"),
                    SegmentTabItem("budgets", "Budgets"),
                    SegmentTabItem("recurring", "Repeats"),
                    SegmentTabItem("goals", "Goals")
                ),
                selectedId = activeTab,
                onSelect = { activeTab = it }
            )
        }

        when (activeTab) {
            // ================= ACCOUNTS & WALLETS =================
            "accounts" -> {
                item {
                    RupeeFlowCard(modifier = Modifier.fillMaxWidth()) {
                        Text("Net Worth Across All Accounts", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = CurrencyFormatter.format(state.dashboard.totalBalance, currency),
                            style = MaterialTheme.typography.displayMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.height(14.dp))
                        Button(
                            onClick = {
                                editingAccount = null
                                showAccountDialog = true
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("add_account_button"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Add Payment Account")
                        }
                    }
                }

                items(state.accounts, key = { it.account.id }) { summary ->
                    val acc = summary.account
                    val typeLabel = AccountType.entries.firstOrNull { it.name == acc.type }?.label ?: acc.type
                    RupeeFlowCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onViewAccountHistory(acc.id) }
                            .testTag("account_card_${acc.id}"),
                        cornerRadius = 20.dp,
                        contentPadding = 16.dp
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(tokens.mintSoftSurface),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = accountIconFor(acc.type),
                                        contentDescription = typeLabel,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Column {
                                    Text(acc.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        "$typeLabel • ${summary.transactionCount} entries",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = CurrencyFormatter.format(summary.currentBalance, currency),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = if (summary.currentBalance >= 0) MaterialTheme.colorScheme.onSurface else tokens.negative
                                )
                                Text(
                                    text = "Open: ${CurrencyFormatter.formatCompact(acc.openingBalance, currency)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Spacer(Modifier.height(12.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(tokens.pill)
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "In: ${CurrencyFormatter.format(summary.totalIncome, currency)}",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = tokens.positive
                            )
                            Text(
                                text = "Out: ${CurrencyFormatter.format(summary.totalExpense, currency)}",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = tokens.negative
                            )
                        }

                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TextButton(onClick = { onViewAccountHistory(acc.id) }) {
                                Text("View History")
                            }
                            Row {
                                IconButton(onClick = {
                                    editingAccount = acc
                                    showAccountDialog = true
                                }) { Icon(Icons.Filled.Edit, contentDescription = "Edit account", modifier = Modifier.size(18.dp)) }
                                if (state.accounts.size > 1) {
                                    IconButton(onClick = { deletingAccount = summary }) {
                                        Icon(Icons.Filled.Delete, contentDescription = "Delete account", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // ================= BUDGETS =================
            "budgets" -> {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Spending Budgets", style = MaterialTheme.typography.titleLarge)
                            Text("Alerts trigger at 50%, 75%, 90%, and 100%", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Button(
                            onClick = {
                                editingBudget = null
                                showBudgetDialog = true
                            },
                            shape = CircleShape,
                            modifier = Modifier.testTag("add_budget_button")
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("New")
                        }
                    }
                }

                if (state.budgets.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Filled.TrackChanges,
                            title = "No budgets configured yet",
                            subtitle = "Create a monthly, weekly, category-wise, or custom period spending limit to track utilization automatically.",
                            actionLabel = "Create Budget",
                            onAction = {
                                editingBudget = null
                                showBudgetDialog = true
                            }
                        )
                    }
                } else {
                    items(state.budgets, key = { it.budget.id }) { item ->
                        val progColor = when (item.alertLevel) {
                            BudgetAlertLevel.EXCEEDED, BudgetAlertLevel.CRITICAL -> tokens.negative
                            BudgetAlertLevel.WARNING -> tokens.warning
                            else -> MaterialTheme.colorScheme.primary
                        }
                        RupeeFlowCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.budget.name, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        "${item.categoryName} • ${item.budget.periodType}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                StatusPillBadge(level = item.alertLevel)
                            }
                            Spacer(Modifier.height(12.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "${CurrencyFormatter.format(item.spent, currency)} spent",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = if (item.remaining >= 0) {
                                        "${CurrencyFormatter.format(item.remaining, currency)} left"
                                    } else {
                                        "${CurrencyFormatter.format(abs(item.remaining), currency)} over"
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (item.remaining >= 0) tokens.positive else tokens.negative
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            LinearProgressIndicator(
                                progress = { (item.utilizationPercent / 100f).coerceIn(0f, 1f) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(10.dp)
                                    .clip(CircleShape),
                                color = progColor,
                                trackColor = tokens.pill
                            )
                            Spacer(Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${item.utilizationPercent.roundToInt()}% of ${CurrencyFormatter.format(item.budget.amountLimit, currency)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row {
                                    IconButton(onClick = {
                                        editingBudget = item.budget
                                        showBudgetDialog = true
                                    }) { Icon(Icons.Filled.Edit, contentDescription = "Edit budget", modifier = Modifier.size(18.dp)) }
                                    IconButton(onClick = { deletingBudget = item.budget }) {
                                        Icon(Icons.Filled.Delete, contentDescription = "Delete budget", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // ================= RECURRING TRANSACTIONS =================
            "recurring" -> {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Recurring Schedules", style = MaterialTheme.typography.titleLarge)
                            Text("Duplicate-safe automatic billing & salary", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = onProcessAllDueRecurring, shape = CircleShape) {
                                Text("Run Due")
                            }
                            Button(
                                onClick = {
                                    editingRecurring = null
                                    showRecurringDialog = true
                                },
                                shape = CircleShape,
                                modifier = Modifier.testTag("add_recurring_button")
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Text("New")
                            }
                        }
                    }
                }

                if (state.recurringRules.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Filled.Repeat,
                            title = "No recurring schedules",
                            subtitle = "Add rent, electricity bills, EMIs, subscriptions, or monthly salary to track upcoming and overdue items.",
                            actionLabel = "Add Recurring Rule",
                            onAction = {
                                editingRecurring = null
                                showRecurringDialog = true
                            }
                        )
                    }
                } else {
                    items(state.recurringRules, key = { it.rule.id }) { item ->
                        val r = item.rule
                        RupeeFlowCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(r.title, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        "${item.categoryName} • ${item.accountName} • ${r.frequency}" +
                                            (r.endDateMillis?.let { " • Ends ${DateUtils.formatDate(it, state.settings.dateFormat.pattern)}" } ?: ""),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = CurrencyFormatter.format(r.amount, currency),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (r.type == TransactionType.INCOME.name) tokens.positive else tokens.negative
                                )
                            }
                            Spacer(Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = when {
                                        !r.isActive -> tokens.pill
                                        item.isOverdue -> tokens.negativeSoft
                                        item.daysUntilDue <= 5 -> tokens.warningSoft
                                        else -> tokens.mintSoftSurface
                                    }
                                ) {
                                    Text(
                                        text = when {
                                            !r.isActive -> "Paused"
                                            item.isOverdue -> "Overdue • ${DateUtils.formatDate(r.nextDueDateMillis, state.settings.dateFormat.pattern)}"
                                            else -> "Next: ${DateUtils.formatDate(r.nextDueDateMillis, state.settings.dateFormat.pattern)}"
                                        },
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = when {
                                            !r.isActive -> MaterialTheme.colorScheme.onSurfaceVariant
                                            item.isOverdue -> tokens.negative
                                            item.daysUntilDue <= 5 -> tokens.warning
                                            else -> tokens.positive
                                        },
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    TextButton(onClick = { onProcessSingleRecurring(r) }) {
                                        Text("Record Now")
                                    }
                                    IconButton(onClick = { onToggleRecurring(r) }) {
                                        Icon(
                                            imageVector = if (r.isActive) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                            contentDescription = "Pause or resume",
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    IconButton(onClick = {
                                        editingRecurring = r
                                        showRecurringDialog = true
                                    }) { Icon(Icons.Filled.Edit, contentDescription = "Edit rule", modifier = Modifier.size(18.dp)) }
                                    IconButton(onClick = { deletingRecurring = r }) {
                                        Icon(Icons.Filled.Delete, contentDescription = "Delete rule", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // ================= SAVINGS GOALS =================
            "goals" -> {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Savings & Financial Goals", style = MaterialTheme.typography.titleLarge)
                            Text("Emergency fund, vehicle, home, education & more", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Button(
                            onClick = {
                                editingGoal = null
                                showGoalDialog = true
                            },
                            shape = CircleShape,
                            modifier = Modifier.testTag("add_goal_button")
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("New")
                        }
                    }
                }

                if (state.savingsGoals.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Filled.Savings,
                            title = "No savings goals yet",
                            subtitle = "Set a target amount and target date to track your savings milestones with live progress.",
                            actionLabel = "Create Savings Goal",
                            onAction = {
                                editingGoal = null
                                showGoalDialog = true
                            }
                        )
                    }
                } else {
                    items(state.savingsGoals, key = { it.goal.id }) { gp ->
                        val g = gp.goal
                        RupeeFlowCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(42.dp)
                                            .clip(CircleShape)
                                            .background(tokens.mintSoftSurface),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Filled.Flag, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    }
                                    Column {
                                        Text(g.name, style = MaterialTheme.typography.titleMedium)
                                        Text(
                                            text = "Target: ${DateUtils.formatDate(g.targetDateMillis, state.settings.dateFormat.pattern)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Surface(
                                    shape = CircleShape,
                                    color = if (g.isCompleted) tokens.mintChipBg else tokens.pill
                                ) {
                                    Text(
                                        text = if (g.isCompleted) "Completed" else "${gp.progressPercent.roundToInt()}%",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = if (g.isCompleted) tokens.positive else MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }
                            Spacer(Modifier.height(12.dp))
                            LinearProgressIndicator(
                                progress = { (gp.progressPercent / 100f).coerceIn(0f, 1f) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(10.dp)
                                    .clip(CircleShape),
                                color = MaterialTheme.colorScheme.primary,
                                trackColor = tokens.pill
                            )
                            Spacer(Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Saved: ${CurrencyFormatter.format(g.currentAmount, currency)}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = tokens.positive
                                )
                                Text(
                                    text = "Remaining: ${CurrencyFormatter.format(gp.remainingAmount, currency)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Button(
                                    onClick = { contributingGoal = g },
                                    shape = CircleShape
                                ) {
                                    Text("+ Update Savings")
                                }
                                Row {
                                    IconButton(onClick = {
                                        editingGoal = g
                                        showGoalDialog = true
                                    }) { Icon(Icons.Filled.Edit, contentDescription = "Edit goal", modifier = Modifier.size(18.dp)) }
                                    IconButton(onClick = { deletingGoal = g }) {
                                        Icon(Icons.Filled.Delete, contentDescription = "Delete goal", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        }

        if (activeTab == "recurring") {
            AdMobBannerSection(
                adUnitId = AdMobConfig.REMINDER_DETAILS_BANNER_ID,
                testTag = "reminder_details_banner_ad"
            )
        }
    }

    // Dialogs
    if (showAccountDialog) {
        AccountEditorDialog(
            existing = editingAccount,
            currency = currency,
            onSave = {
                onSaveAccount(it)
                showAccountDialog = false
            },
            onDismiss = { showAccountDialog = false }
        )
    }

    deletingAccount?.let { summary ->
        ConfirmDeleteDialog(
            title = "Delete Account?",
            message = "Delete \"${summary.account.name}\" and its ${summary.transactionCount} linked transaction(s)? This cannot be undone.",
            onConfirm = {
                onDeleteAccount(summary.account.id)
                deletingAccount = null
            },
            onDismiss = { deletingAccount = null }
        )
    }

    if (showBudgetDialog) {
        BudgetEditorDialog(
            existing = editingBudget,
            expenseCategories = state.expenseCategories,
            currency = currency,
            datePattern = state.settings.dateFormat.pattern,
            onSave = {
                onSaveBudget(it)
                showBudgetDialog = false
            },
            onDismiss = { showBudgetDialog = false }
        )
    }

    deletingBudget?.let { b ->
        ConfirmDeleteDialog(
            title = "Delete Budget?",
            message = "Remove budget \"${b.name}\"?",
            onConfirm = {
                onDeleteBudget(b.id)
                deletingBudget = null
            },
            onDismiss = { deletingBudget = null }
        )
    }

    if (showRecurringDialog) {
        RecurringEditorDialog(
            existing = editingRecurring,
            categories = state.categories,
            accounts = state.accounts.map { it.account },
            currency = currency,
            datePattern = state.settings.dateFormat.pattern,
            onSave = {
                onSaveRecurring(it)
                showRecurringDialog = false
            },
            onDismiss = { showRecurringDialog = false }
        )
    }

    deletingRecurring?.let { r ->
        ConfirmDeleteDialog(
            title = "Delete Recurring Rule?",
            message = "Stop and delete \"${r.title}\"? Previously recorded transactions will remain intact.",
            onConfirm = {
                onDeleteRecurring(r.id)
                deletingRecurring = null
            },
            onDismiss = { deletingRecurring = null }
        )
    }

    if (showGoalDialog) {
        SavingsGoalEditorDialog(
            existing = editingGoal,
            currency = currency,
            datePattern = state.settings.dateFormat.pattern,
            onSave = {
                onSaveGoal(it)
                showGoalDialog = false
            },
            onDismiss = { showGoalDialog = false }
        )
    }

    contributingGoal?.let { g ->
        GoalContributionDialog(
            goal = g,
            currency = currency,
            onContribute = { delta ->
                onContributeGoal(g, delta)
                contributingGoal = null
            },
            onDismiss = { contributingGoal = null }
        )
    }

    deletingGoal?.let { g ->
        ConfirmDeleteDialog(
            title = "Delete Savings Goal?",
            message = "Remove goal \"${g.name}\"?",
            onConfirm = {
                onDeleteGoal(g.id)
                deletingGoal = null
            },
            onDismiss = { deletingGoal = null }
        )
    }
}
