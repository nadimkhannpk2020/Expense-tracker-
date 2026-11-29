package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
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
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.IncomeExpenseBarChart
import com.example.ui.components.MonthlyTrendLineChart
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
    onOpenPlanning: () -> Unit,
    onOpenAddTransaction: (String) -> Unit,
    onEditTransaction: (TransactionEntity) -> Unit,
    onSelectDateFilter: (DateFilterRange, Long?, Long?) -> Unit,
    onShiftMonth: (Int) -> Unit,
    onSaveQuickBudgetLimit: (BudgetEntity) -> Unit,
    onSetDailyCap: (Double) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = RupeeFlowThemeTokens.colors
    val currency = state.settings.currency
    val d = state.dashboard

    var showPeriodDropdown by remember { mutableStateOf(false) }
    var showMonthDropdown by remember { mutableStateOf(false) }
    var showSetLimitDialog by remember { mutableStateOf(false) }
    var showDailyCapDialog by remember { mutableStateOf(false) }
    var showCustomRangeDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(tokens.canvas),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Top App Bar matching Screenshot 1 (Brand Mark, Month Pill, Theme Toggle, Alerts, Emerald Profile Circle)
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
                    // Quick Month pill (matches "Oct ▾")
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
                                text = { Text("Jump to Current Month") },
                                onClick = {
                                    onSelectDateFilter(DateFilterRange.THIS_MONTH, null, null)
                                    showMonthDropdown = false
                                }
                            )
                        }
                    }

                    // Theme Toggle circle (matches Sun icon)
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

                    // Notifications bell with live badge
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

                    // Emerald Profile / Settings circle (matches Screenshot 1 right profile badge)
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

        // 2. Date Period Selector Pill & ON TRACK Status Pill (matches Screenshot 1 row 2)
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
                                    if (range == DateFilterRange.CUSTOM) {
                                        showCustomRangeDialog = true
                                    } else {
                                        onSelectDateFilter(range, null, null)
                                    }
                                }
                            )
                        }
                    }
                }

                StatusPillBadge(level = d.budgetStatus)
            }
        }

        // 3. Primary Hero Card (EXACT layout of Screenshot 1: Total Spent, Today's Spend mini-card, Budget bar, View Report & Set Limit)
        item {
            HeroSpendAndBudgetCard(
                state = state,
                onViewReport = onOpenReports,
                onSetLimit = { showSetLimitDialog = true }
            )
        }

        // 4. Side-by-Side Editorial Photo Cards (EXACT layout of Screenshot 1: Smart Daily Cap chai photo + Transit metro photo)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                PhotoInsightCard(
                    drawableRes = R.drawable.img_daily_cap_chai,
                    label = if (d.smartDailyCap > 0.0) {
                        "Smart Daily Cap: ${CurrencyFormatter.format(d.smartDailyCap, currency, includeDecimals = false)}"
                    } else {
                        "Set Smart Daily Cap"
                    },
                    contentDescription = "Smart Daily Cap insight card",
                    onClick = { showDailyCapDialog = true },
                    modifier = Modifier
                        .weight(1.35f)
                        .height(112.dp)
                        .testTag("smart_daily_cap_card")
                )

                PhotoInsightCard(
                    drawableRes = R.drawable.img_transit_metro,
                    label = "${d.transitOrSecondCategoryName.substringBefore(" ")} ${CurrencyFormatter.format(d.transitOrSecondCategoryAmount, currency, includeDecimals = false)}",
                    contentDescription = "Category spend spotlight card",
                    onClick = onOpenReports,
                    modifier = Modifier
                        .weight(0.95f)
                        .height(112.dp)
                        .testTag("transit_spotlight_card")
                )
            }
        }

        // 5. Category Breakdown Donut Chart Card (EXACT layout of Screenshot 1)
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

        // 6. Complete Financial Overview KPI Strip (Total Balance, Available Balance, Monthly Income, Weekly Spend, Savings Rate)
        item {
            FinancialOverviewGrid(
                state = state,
                onOpenAccounts = onOpenPlanning,
                onAddIncome = { onOpenAddTransaction(TransactionType.INCOME.name) }
            )
        }

        // 7. Income vs Expense & Monthly Financial Trend Charts
        item {
            RupeeFlowCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Income vs Expense",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "6 Months",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                IncomeExpenseBarChart(points = state.monthlyTrend, currency = currency)
                Spacer(modifier = Modifier.height(20.dp))
                Text(
                    text = "Monthly Savings Trend",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(10.dp))
                MonthlyTrendLineChart(points = state.monthlyTrend, currency = currency)
            }
        }

        // 8. Upcoming Recurring Payments Preview
        val upcomingRecurring = state.recurringRules.filter { it.rule.isActive }.take(3)
        if (upcomingRecurring.isNotEmpty()) {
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
                            Icon(
                                imageVector = Icons.Filled.Repeat,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "Upcoming Recurring",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Text(
                            text = "Manage",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .clickable { onOpenPlanning() }
                                .padding(4.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    upcomingRecurring.forEachIndexed { index, item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.rule.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (item.isOverdue) {
                                        "Overdue • ${DateUtils.formatDate(item.rule.nextDueDateMillis, state.settings.dateFormat.pattern)}"
                                    } else {
                                        "Due ${DateUtils.formatDate(item.rule.nextDueDateMillis, state.settings.dateFormat.pattern)} • ${item.rule.frequency}"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (item.isOverdue) tokens.negative else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = CurrencyFormatter.format(item.rule.amount, currency),
                                style = MaterialTheme.typography.titleSmall,
                                color = if (item.rule.type == TransactionType.INCOME.name) tokens.positive else tokens.negative
                            )
                        }
                        if (index < upcomingRecurring.lastIndex) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(1.dp)
                                    .background(tokens.border.copy(alpha = 0.5f))
                            )
                        }
                    }
                }
            }
        }

        // 9. Recent Transactions Section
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
                    subtitle = "Add your first income or expense manually, by voice, or by scanning a receipt to see live insights here.",
                    actionLabel = "Add First Expense",
                    onAction = { onOpenAddTransaction(TransactionType.EXPENSE.name) }
                )
            }
        } else {
            items(recent, key = { it.id }) { tx ->
                TransactionSummaryRowCard(
                    tx = tx,
                    categoryName = tx.categoryId?.let { state.categoryMap[it]?.name }
                        ?: if (tx.type == TransactionType.TRANSFER.name) "Account Transfer" else "Uncategorized",
                    iconName = tx.categoryId?.let { state.categoryMap[it]?.iconName } ?: "Category",
                    accountName = state.accountMap[tx.accountId]?.name ?: "Account",
                    toAccountName = tx.toAccountId?.let { state.accountMap[it]?.name },
                    currency = currency,
                    datePattern = state.settings.dateFormat.pattern,
                    onClick = { onEditTransaction(tx) }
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
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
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

    if (showDailyCapDialog) {
        QuickDailyCapDialog(
            currentCap = d.smartDailyCap,
            currency = currency,
            onSave = { cap ->
                onSetDailyCap(cap)
                showDailyCapDialog = false
            },
            onDismiss = { showDailyCapDialog = false }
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
}

@Composable
private fun HeroSpendAndBudgetCard(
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
        DateFilterRange.THIS_MONTH -> "TOTAL SPENT THIS MONTH"
        DateFilterRange.LAST_MONTH -> "TOTAL SPENT LAST MONTH"
        DateFilterRange.THIS_YEAR -> "TOTAL SPENT THIS YEAR"
        DateFilterRange.CUSTOM -> "TOTAL SPENT (CUSTOM)"
        DateFilterRange.ALL_TIME -> "TOTAL SPENT ALL TIME"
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
                // Top split: Total Spent on left, Today's Spend soft tile on right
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

                    // Today's Spend rounded sub-card (matches Screenshot 1 right block)
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = tokens.pill.copy(alpha = 0.9f)
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalAlignment = Alignment.Start
                        ) {
                            Text(
                                text = stringResource(R.string.dashboard_todays_spend),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Text(
                                    text = CurrencyFormatter.format(d.todaysExpenses, currency, includeDecimals = false),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                if (d.todayDeltaPercent != 0) {
                                    val down = d.todayDeltaPercent < 0
                                    Text(
                                        text = "${if (down) "↓" else "↑"}${abs(d.todayDeltaPercent)}%",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = if (down) tokens.positive else tokens.negative
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                // Budget utilization row + left badge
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
                            "No monthly budget limit set yet"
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
                                "Tap Set Limit"
                            },
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = if (hasBudget && d.overallBudgetRemaining < 0) tokens.negative else tokens.positive,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                val progressFraction = if (hasBudget) {
                    (d.budgetUtilizationPercent / 100f).coerceIn(0f, 1f)
                } else 0f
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
                        text = if (hasBudget) "${d.budgetUtilizationPercent.roundToInt()}% consumed" else "0% consumed",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "${d.daysRemainingInMonth} days remaining",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(modifier = Modifier.height(18.dp))

                // Two equal action pills (EXACT match to Screenshot 1: View Report & Set Limit)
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
                                text = stringResource(R.string.dashboard_set_limit),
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
private fun PhotoInsightCard(
    drawableRes: Int,
    label: String,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable { onClick() }
    ) {
        Image(
            painter = painterResource(id = drawableRes),
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.72f))
                    )
                )
        )
        Text(
            text = label,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(horizontal = 12.dp, vertical = 10.dp)
        )
    }
}

@Composable
private fun FinancialOverviewGrid(
    state: RupeeFlowUiState,
    onOpenAccounts: () -> Unit,
    onAddIncome: () -> Unit
) {
    val tokens = RupeeFlowThemeTokens.colors
    val currency = state.settings.currency
    val d = state.dashboard

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Financial Overview",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = "+ Add Income",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { onAddIncome() }
                    .padding(horizontal = 6.dp, vertical = 4.dp)
                    .testTag("dashboard_add_income_button")
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            MetricMiniCard(
                label = "Total Balance",
                value = CurrencyFormatter.format(d.totalBalance, currency),
                sub = "Avail: ${CurrencyFormatter.formatCompact(d.availableBalance, currency)}",
                accentColor = MaterialTheme.colorScheme.primary,
                onClick = onOpenAccounts,
                modifier = Modifier.weight(1f)
            )
            MetricMiniCard(
                label = "Monthly Income",
                value = CurrencyFormatter.format(d.monthlyIncome, currency),
                sub = "All-time: ${CurrencyFormatter.formatCompact(d.totalIncomeAllTime, currency)}",
                accentColor = tokens.positive,
                onClick = onAddIncome,
                modifier = Modifier.weight(1f)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            MetricMiniCard(
                label = "Weekly Expenses",
                value = CurrencyFormatter.format(d.weeklyExpenses, currency),
                sub = "All-time: ${CurrencyFormatter.formatCompact(d.totalExpensesAllTime, currency)}",
                accentColor = tokens.negative,
                onClick = {},
                modifier = Modifier.weight(1f)
            )
            MetricMiniCard(
                label = "Monthly Savings",
                value = CurrencyFormatter.format(d.monthlySavings, currency),
                sub = "Rate: ${d.monthlySavingsRatePercent.roundToInt()}%",
                accentColor = if (d.monthlySavings >= 0) tokens.positive else tokens.negative,
                onClick = onOpenAccounts,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun MetricMiniCard(
    label: String,
    value: String,
    sub: String,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    RupeeFlowCard(
        modifier = modifier.clickable { onClick() },
        cornerRadius = 18.dp,
        contentPadding = 14.dp
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            color = accentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = sub,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun TransactionSummaryRowCard(
    tx: TransactionEntity,
    categoryName: String,
    iconName: String,
    accountName: String,
    toAccountName: String?,
    currency: CurrencyOption,
    datePattern: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = RupeeFlowThemeTokens.colors
    val isIncome = tx.type == TransactionType.INCOME.name
    val isTransfer = tx.type == TransactionType.TRANSFER.name
    val iconBg = when {
        isIncome -> tokens.mintSoftSurface
        isTransfer -> tokens.transferSoft
        else -> tokens.pill
    }
    val iconTint = when {
        isIncome -> tokens.positive
        isTransfer -> tokens.transfer
        else -> MaterialTheme.colorScheme.primary
    }
    val amountColor = when {
        isIncome -> tokens.positive
        isTransfer -> tokens.transfer
        else -> MaterialTheme.colorScheme.onSurface
    }
    val prefix = when {
        isIncome -> "+"
        isTransfer -> ""
        else -> "-"
    }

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
                    imageVector = if (isTransfer) Icons.Filled.SwapHoriz else categoryIconFor(iconName),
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
                    text = if (isTransfer && toAccountName != null) {
                        "$accountName → $toAccountName • ${DateUtils.formatDate(tx.dateMillis, datePattern)}"
                    } else {
                        "$categoryName • $accountName • ${tx.paymentMethod}"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = prefix + CurrencyFormatter.format(tx.amount, currency),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = amountColor
                )
                Text(
                    text = DateUtils.formatDate(tx.dateMillis, datePattern),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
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
        title = { Text("Set Monthly Spending Limit", style = MaterialTheme.typography.titleLarge) },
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
                }
            ) {
                Text("Save Limit")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun QuickDailyCapDialog(
    currentCap: Double,
    currency: CurrencyOption,
    onSave: (Double) -> Unit,
    onDismiss: () -> Unit
) {
    var capText by remember {
        mutableStateOf(if (currentCap > 0.0) currentCap.roundToInt().toString() else "")
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Smart Daily Cap", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Leave blank or 0 to auto-calculate from your remaining monthly budget, or set a custom daily spending cap.",
                    style = MaterialTheme.typography.bodyMedium
                )
                OutlinedTextField(
                    value = capText,
                    onValueChange = { capText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                    label = { Text("Daily Cap (${currency.symbol})") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = { onSave(capText.toDoubleOrNull() ?: 0.0) }) {
                Text("Update")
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
