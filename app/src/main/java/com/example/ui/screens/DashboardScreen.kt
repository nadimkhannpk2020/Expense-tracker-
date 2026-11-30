package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.BudgetEntity
import com.example.data.local.TransactionEntity
import com.example.data.model.BudgetPeriod
import com.example.data.model.CurrencyOption
import com.example.data.model.DateFilterRange
import com.example.data.model.TransactionType
import com.example.ui.components.CategoryDonutChart
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.RupeeFlowBrandMark
import com.example.ui.components.RupeeFlowCard
import com.example.ui.components.RupeeFlowDatePickerDialog
import com.example.ui.components.StatusPillBadge
import com.example.ui.components.categoryIconFor
import com.example.ui.theme.RupeeFlowThemeTokens
import com.example.util.CurrencyFormatter
import com.example.util.DateUtils
import com.example.viewmodel.BudgetAlertLevel
import com.example.viewmodel.RupeeFlowUiState
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun DashboardScreen(
    state: RupeeFlowUiState,
    onToggleTheme: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenReports: () -> Unit,
    onOpenLedger: () -> Unit,
    onOpenUdhar: () -> Unit,
    onOpenAddTransaction: (String) -> Unit,
    onEditTransaction: (TransactionEntity) -> Unit,
    onDeleteTransaction: (Long) -> Unit,
    onSelectDateFilter: (DateFilterRange, Long?, Long?) -> Unit,
    onShiftMonth: (Int) -> Unit,
    onSaveQuickBudgetLimit: (BudgetEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = RupeeFlowThemeTokens.colors
    val currency = state.settings.currency
    val d = state.dashboard

    var showPeriodDropdown by remember { mutableStateOf(false) }
    var showMonthDropdown by remember { mutableStateOf(false) }
    var showSetLimitDialog by remember { mutableStateOf(false) }
    var showCustomRangeDialog by remember { mutableStateOf(false) }
    var deletingTx by remember { mutableStateOf<TransactionEntity?>(null) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(tokens.canvas),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Top App Bar (Brand Mark, Month Pill, Theme Toggle, Alerts, Emerald Profile Circle)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                RupeeFlowBrandMark(
                    appTitle = state.settings.appTitle,
                    subtitle = "by Hamiflab",
                    modifier = Modifier.weight(1f)
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box {
                        Surface(
                            modifier = Modifier
                                .defaultMinSize(minHeight = 40.dp)
                                .clip(CircleShape)
                                .clickable { showMonthDropdown = true }
                                .testTag("dashboard_month_pill"),
                            shape = CircleShape,
                            color = tokens.pill
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = DateUtils.formatShortMonth(state.selectedReferenceMonthMillis),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Icon(
                                    imageVector = Icons.Filled.KeyboardArrowDown,
                                    contentDescription = "Select month",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        DropdownMenu(
                            expanded = showMonthDropdown,
                            onDismissRequest = { showMonthDropdown = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Previous Month") },
                                onClick = {
                                    onShiftMonth(-1)
                                    showMonthDropdown = false
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Next Month") },
                                onClick = {
                                    onShiftMonth(1)
                                    showMonthDropdown = false
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Current Month") },
                                onClick = {
                                    onSelectDateFilter(DateFilterRange.THIS_MONTH, null, null)
                                    showMonthDropdown = false
                                }
                            )
                        }
                    }

                    Surface(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .clickable { onToggleTheme() }
                            .testTag("theme_toggle_button"),
                        shape = CircleShape,
                        color = tokens.pill
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (state.settings.darkTheme) Icons.Filled.LightMode else Icons.Filled.DarkMode,
                                contentDescription = stringResource(R.string.cd_theme_toggle),
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    Surface(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .clickable { onOpenNotifications() }
                            .testTag("notifications_button"),
                        shape = CircleShape,
                        color = tokens.pill
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            BadgedBox(
                                badge = {
                                    if (state.notifications.isNotEmpty()) {
                                        Badge(containerColor = MaterialTheme.colorScheme.error) {
                                            Text(state.notifications.size.coerceAtMost(9).toString())
                                        }
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Notifications,
                                    contentDescription = stringResource(R.string.cd_notifications),
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }

                    Surface(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .clickable { onOpenSettings() }
                            .testTag("profile_settings_button"),
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.Person,
                                contentDescription = stringResource(R.string.cd_settings),
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                    }
                }
            }
        }

        // 2. Date Period Selector Pill & Status Badge
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box {
                    Surface(
                        modifier = Modifier
                            .defaultMinSize(minHeight = 40.dp)
                            .clip(CircleShape)
                            .clickable { showPeriodDropdown = true }
                            .testTag("dashboard_period_filter"),
                        shape = CircleShape,
                        color = tokens.card,
                        shadowElevation = if (tokens.isDark) 0.dp else 1.dp,
                        border = BorderStroke(1.dp, tokens.border.copy(alpha = 0.6f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CalendarMonth,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = when (state.dashboardDateFilter) {
                                    DateFilterRange.THIS_MONTH -> DateUtils.formatMonthYear(state.selectedReferenceMonthMillis)
                                    DateFilterRange.CUSTOM -> {
                                        val s = state.dashboardCustomStartMillis?.let { DateUtils.formatDate(it, "dd MMM") } ?: "Start"
                                        val e = state.dashboardCustomEndMillis?.let { DateUtils.formatDate(it, "dd MMM") } ?: "End"
                                        "$s – $e"
                                    }
                                    else -> state.dashboardDateFilter.label
                                },
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Icon(
                                imageVector = Icons.Filled.KeyboardArrowDown,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    DropdownMenu(
                        expanded = showPeriodDropdown,
                        onDismissRequest = { showPeriodDropdown = false }
                    ) {
                        listOf(
                            DateFilterRange.TODAY,
                            DateFilterRange.THIS_WEEK,
                            DateFilterRange.THIS_MONTH,
                            DateFilterRange.LAST_MONTH,
                            DateFilterRange.THIS_YEAR,
                            DateFilterRange.CUSTOM
                        ).forEach { range ->
                            DropdownMenuItem(
                                text = { Text(range.label) },
                                onClick = {
                                    showPeriodDropdown = false
                                    if (range == DateFilterRange.CUSTOM) showCustomRangeDialog = true
                                    else onSelectDateFilter(range, null, null)
                                }
                            )
                        }
                    }
                }

                StatusPillBadge(level = d.budgetStatus)
            }
        }

        // A & B. Monthly Overview + Optional Budget Overview Hero Card (Reference Screenshot Aesthetic)
        item {
            MonthlyOverviewHeroCard(
                state = state,
                onViewReport = onOpenReports,
                onSetLimit = { showSetLimitDialog = true }
            )
        }

        // C. Udhar Summary Card (Total to Receive, Total to Pay, Outstanding Receivable & Payable + View All)
        item {
            UdharDashboardSummaryCard(
                state = state,
                onViewAll = onOpenUdhar
            )
        }

        // D. Category Breakdown Donut Chart Card
        item {
            RupeeFlowCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.dashboard_category_breakdown),
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary)
                        )
                    }
                    Text(
                        text = stringResource(R.string.dashboard_see_all),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onOpenReports() }
                            .padding(horizontal = 6.dp, vertical = 4.dp)
                            .testTag("category_see_all_button")
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))
                CategoryDonutChart(
                    items = state.categoryBreakdown,
                    currency = currency
                )
            }
        }

        // E. Recent Transactions Section (tap to edit, delete with confirmation)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Recent Transactions",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "View All",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onOpenLedger() }
                        .padding(horizontal = 6.dp, vertical = 4.dp)
                        .testTag("recent_transactions_view_all")
                )
            }
        }

        val recent = state.periodTransactions.take(6)
        if (recent.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Filled.ReceiptLong,
                    title = "No transactions recorded yet",
                    subtitle = "Tap the green (+) button below to record your first expense, income, or Udhar entry.",
                    actionLabel = "Add First Expense",
                    onAction = { onOpenAddTransaction(TransactionType.EXPENSE.name) }
                )
            }
        } else {
            items(recent, key = { it.id }) { tx ->
                TransactionSummaryRowCard(
                    tx = tx,
                    categoryName = tx.categoryId?.let { state.categoryMap[it]?.name } ?: "Other",
                    iconName = tx.categoryId?.let { state.categoryMap[it]?.iconName } ?: "Category",
                    accountName = state.accountMap[tx.accountId]?.name ?: "Account",
                    currency = currency,
                    datePattern = state.settings.dateFormat.pattern,
                    onClick = { onEditTransaction(tx) },
                    onDelete = { deletingTx = tx }
                )
            }
        }

        // Developer Credit Footer
        item {
            Text(
                text = stringResource(R.string.developer_credit),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp, bottom = 4.dp),
                textAlign = TextAlign.Center
            )
        }
    }

    if (showSetLimitDialog) {
        QuickBudgetLimitDialog(
            currentLimit = d.overallBudgetLimit,
            existingOverall = state.budgets.firstOrNull { it.budget.categoryId == null }?.budget,
            currency = currency,
            onSave = { budget ->
                onSaveQuickBudgetLimit(budget)
                showSetLimitDialog = false
            },
            onDismiss = { showSetLimitDialog = false }
        )
    }

    if (showCustomRangeDialog) {
        CustomDateRangeDialog(
            initialStart = state.dashboardCustomStartMillis ?: DateUtils.startOfDay(System.currentTimeMillis()),
            initialEnd = state.dashboardCustomEndMillis ?: DateUtils.endOfDay(System.currentTimeMillis()),
            datePattern = state.settings.dateFormat.pattern,
            onApply = { s, e ->
                onSelectDateFilter(DateFilterRange.CUSTOM, s, e)
                showCustomRangeDialog = false
            },
            onDismiss = { showCustomRangeDialog = false }
        )
    }

    deletingTx?.let { tx ->
        ConfirmDeleteDialog(
            title = "Delete Transaction?",
            message = "Delete \"${tx.title}\" (${CurrencyFormatter.format(tx.amount, currency)})? All totals and budgets will recalculate immediately.",
            onConfirm = {
                onDeleteTransaction(tx.id)
                deletingTx = null
            },
            onDismiss = { deletingTx = null }
        )
    }
}

@Composable
private fun MonthlyOverviewHeroCard(
    state: RupeeFlowUiState,
    onViewReport: () -> Unit,
    onSetLimit: () -> Unit
) {
    val tokens = RupeeFlowThemeTokens.colors
    val currency = state.settings.currency
    val d = state.dashboard
    val (majorAmount, minorAmount) = CurrencyFormatter.formatSplit(d.periodExpenses, currency)
    val periodHeading = when (state.dashboardDateFilter) {
        DateFilterRange.TODAY -> "TOTAL SPENT TODAY"
        DateFilterRange.THIS_WEEK -> "TOTAL SPENT THIS WEEK"
        DateFilterRange.THIS_MONTH -> "MONTHLY EXPENSE"
        DateFilterRange.LAST_MONTH -> "LAST MONTH EXPENSE"
        DateFilterRange.THIS_YEAR -> "THIS YEAR EXPENSE"
        DateFilterRange.CUSTOM -> "CUSTOM PERIOD EXPENSE"
        DateFilterRange.ALL_TIME -> "ALL-TIME EXPENSE"
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(26.dp),
        colors = CardDefaults.cardColors(containerColor = tokens.card),
        elevation = CardDefaults.cardElevation(defaultElevation = if (tokens.isDark) 0.dp else 3.dp),
        border = BorderStroke(1.dp, tokens.border.copy(alpha = 0.5f))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            tokens.mintHeroAura.copy(alpha = if (tokens.isDark) 0.45f else 0.78f),
                            tokens.card
                        ),
                        radius = 700f
                    )
                )
                .padding(20.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Top Split: Monthly Expense on left + Today's Expense & Income on right
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = periodHeading,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 0.8.sp
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(
                                text = majorAmount,
                                style = MaterialTheme.typography.displayMedium.copy(
                                    fontSize = 34.sp,
                                    fontWeight = FontWeight.ExtraBold
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = minorAmount,
                                style = MaterialTheme.typography.titleMedium,
                                color = tokens.mutedText,
                                modifier = Modifier.padding(bottom = 4.dp, start = 1.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = tokens.pill.copy(alpha = 0.92f)
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            horizontalAlignment = Alignment.Start
                        ) {
                            Text(
                                text = "Today",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Exp: ${CurrencyFormatter.format(d.todaysExpenses, currency, false)}",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = tokens.negative
                            )
                            Text(
                                text = "Inc: ${CurrencyFormatter.format(d.todaysIncome, currency, false)}",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = tokens.positive
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Monthly Income & Net Savings Strip
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp),
                        color = tokens.mintSoftSurface
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                            Text(
                                text = "Monthly Income",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = CurrencyFormatter.format(d.monthlyIncome, currency, false),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = tokens.positive,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp),
                        color = tokens.pill
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                            Text(
                                text = "Net Savings / Balance",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = CurrencyFormatter.format(d.monthlySavings, currency, false),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (d.monthlySavings >= 0) tokens.positive else tokens.negative,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Optional Budget Progress Bar
                val hasBudget = d.overallBudgetLimit > 0.0
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (hasBudget) {
                            "${CurrencyFormatter.format(d.overallBudgetSpent, currency, false)} of ${CurrencyFormatter.format(d.overallBudgetLimit, currency, false)} budget"
                        } else {
                            "Monthly budget (optional)"
                        },
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        shape = CircleShape,
                        color = if (hasBudget && d.overallBudgetRemaining < 0) tokens.negativeSoft else tokens.mintChipBg
                    ) {
                        Text(
                            text = if (hasBudget) {
                                if (d.overallBudgetRemaining >= 0) {
                                    "${CurrencyFormatter.format(d.overallBudgetRemaining, currency, false)} left"
                                } else {
                                    "${CurrencyFormatter.format(abs(d.overallBudgetRemaining), currency, false)} over"
                                }
                            } else {
                                "Set Budget"
                            },
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = if (hasBudget && d.overallBudgetRemaining < 0) tokens.negative else tokens.positive,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                if (hasBudget) {
                    Spacer(modifier = Modifier.height(10.dp))
                    val progressFraction = (d.budgetUtilizationPercent / 100f).coerceIn(0f, 1f)
                    val progressColor = when (d.budgetStatus) {
                        BudgetAlertLevel.EXCEEDED, BudgetAlertLevel.CRITICAL -> tokens.negative
                        BudgetAlertLevel.WARNING -> tokens.warning
                        else -> MaterialTheme.colorScheme.primary
                    }
                    LinearProgressIndicator(
                        progress = { progressFraction },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(CircleShape),
                        color = progressColor,
                        trackColor = tokens.pill
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "${d.budgetUtilizationPercent.roundToInt()}% consumed",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "${d.daysRemainingInMonth} days remaining",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Two Action Buttons: View Report & Set / Edit Budget
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onViewReport() }
                            .testTag("hero_view_report_button"),
                        shape = RoundedCornerShape(14.dp),
                        color = tokens.pill
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.BarChart,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.dashboard_view_report),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onSetLimit() }
                            .testTag("hero_set_limit_button"),
                        shape = RoundedCornerShape(14.dp),
                        color = tokens.pill
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Tune,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (hasBudget) "Edit Budget" else "Set Budget",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun UdharDashboardSummaryCard(
    state: RupeeFlowUiState,
    onViewAll: () -> Unit
) {
    val tokens = RupeeFlowThemeTokens.colors
    val currency = state.settings.currency
    val u = state.udharSummary

    RupeeFlowCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 22.dp, contentPadding = 16.dp) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(tokens.mintSoftSurface),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.People,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Column {
                    Text(
                        text = "Udhar Summary (Len-Den)",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${state.udharContacts.size} contacts • ${state.groups.size} groups",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Text(
                text = "View All",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { onViewAll() }
                    .padding(horizontal = 6.dp, vertical = 4.dp)
                    .testTag("dashboard_udhar_view_all")
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onViewAll() },
                shape = RoundedCornerShape(14.dp),
                color = tokens.mintSoftSurface
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = "Outstanding Receivable",
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.positive,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = CurrencyFormatter.format(u.totalOutstandingReceivable, currency, false),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = tokens.positive,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Total Lent: ${CurrencyFormatter.formatCompact(u.totalToReceive, currency)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Surface(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onViewAll() },
                shape = RoundedCornerShape(14.dp),
                color = tokens.negativeSoft
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = "Outstanding Payable",
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.negative,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = CurrencyFormatter.format(u.totalOutstandingPayable, currency, false),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = tokens.negative,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Total Borrowed: ${CurrencyFormatter.formatCompact(u.totalToPay, currency)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
fun TransactionSummaryRowCard(
    tx: TransactionEntity,
    categoryName: String,
    iconName: String,
    accountName: String,
    currency: CurrencyOption,
    datePattern: String,
    onClick: () -> Unit,
    onDelete: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val tokens = RupeeFlowThemeTokens.colors
    val isIncome = tx.type == TransactionType.INCOME.name
    val iconBg = if (isIncome) tokens.mintSoftSurface else tokens.pill
    val iconTint = if (isIncome) tokens.positive else MaterialTheme.colorScheme.primary
    val amountColor = if (isIncome) tokens.positive else tokens.negative
    val prefix = if (isIncome) "+" else "-"

    RupeeFlowCard(
        modifier = modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .testTag("tx_row_${tx.id}"),
        cornerRadius = 18.dp,
        contentPadding = 14.dp
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(iconBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = categoryIconFor(iconName),
                    contentDescription = categoryName,
                    tint = iconTint,
                    modifier = Modifier.size(21.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = tx.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "$categoryName • $accountName • ${DateUtils.formatDate(tx.dateMillis, datePattern)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = prefix + CurrencyFormatter.format(tx.amount, currency),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = amountColor
                )
                Text(
                    text = if (isIncome) "Income" else "Expense",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (onDelete != null) {
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Delete,
                        contentDescription = "Delete transaction",
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickBudgetLimitDialog(
    currentLimit: Double,
    existingOverall: BudgetEntity?,
    currency: CurrencyOption,
    onSave: (BudgetEntity) -> Unit,
    onDismiss: () -> Unit
) {
    var amountText by remember {
        mutableStateOf(if (currentLimit > 0.0) currentLimit.toLong().toString() else "")
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Set Monthly Budget Limit", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Track overall monthly consumption with automatic 50%, 75%, 90%, and 100% alerts.",
                    style = MaterialTheme.typography.bodyMedium
                )
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                    label = { Text("Monthly Limit (${currency.symbol})") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val value = amountText.toDoubleOrNull() ?: 0.0
                    if (value > 0.0) {
                        onSave(
                            existingOverall?.copy(amountLimit = value)
                                ?: BudgetEntity(
                                    name = "Monthly Overall Budget",
                                    categoryId = null,
                                    amountLimit = value,
                                    periodType = BudgetPeriod.MONTHLY.name
                                )
                        )
                    }
                },
                enabled = (amountText.toDoubleOrNull() ?: 0.0) > 0.0
            ) {
                Text("Save Budget")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun CustomDateRangeDialog(
    initialStart: Long,
    initialEnd: Long,
    datePattern: String,
    onApply: (Long, Long) -> Unit,
    onDismiss: () -> Unit
) {
    var startMillis by remember { mutableStateOf(initialStart) }
    var endMillis by remember { mutableStateOf(initialEnd) }
    var pickingStart by remember { mutableStateOf(false) }
    var pickingEnd by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Custom Date Range", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { pickingStart = true },
                    color = RupeeFlowThemeTokens.colors.pill
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Start Date", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            DateUtils.formatDate(startMillis, datePattern),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { pickingEnd = true },
                    color = RupeeFlowThemeTokens.colors.pill
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("End Date", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            DateUtils.formatDate(endMillis, datePattern),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { onApply(startMillis, endMillis) }) { Text("Apply") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )

    if (pickingStart) {
        RupeeFlowDatePickerDialog(
            initialMillis = startMillis,
            onDateSelected = {
                startMillis = it
                pickingStart = false
            },
            onDismiss = { pickingStart = false }
        )
    }
    if (pickingEnd) {
        RupeeFlowDatePickerDialog(
            initialMillis = endMillis,
            onDateSelected = {
                endMillis = it
                pickingEnd = false
            },
            onDismiss = { pickingEnd = false }
        )
    }
}
