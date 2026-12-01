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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Repeat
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
import com.example.ui.components.CategoryHorizontalBarList
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.IncomeExpenseBarChart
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
    onOpenRepeats: () -> Unit,
    onOpenAddTransaction: (String) -> Unit,
    onOpenQuickExpenseMode: (String) -> Unit,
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

    var showMonthDropdown by remember { mutableStateOf(false) }
    var showSetLimitDialog by remember { mutableStateOf(false) }
    var showCustomRangeDialog by remember { mutableStateOf(false) }
    var deletingTx by remember { mutableStateOf<TransactionEntity?>(null) }

    val friendsNetBalance = state.udharSummary.totalOutstandingReceivable - state.udharSummary.totalOutstandingPayable
    val upcomingRules = remember(state.recurringRules) {
        state.recurringRules.filter { it.rule.isActive }.sortedBy { it.rule.nextDueDateMillis }.take(4)
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(tokens.canvas),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Clean Top Header (Profile Icon, Brand, Month Selector, Theme, Notification Bell)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        modifier = Modifier
                            .size(42.dp)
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
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }

                    RupeeFlowBrandMark(
                        appTitle = state.settings.appTitle,
                        subtitle = "by Hamiflab",
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box {
                        Surface(
                            modifier = Modifier
                                .defaultMinSize(minHeight = 40.dp)
                                .clip(CircleShape)
                                .clickable { showMonthDropdown = true }
                                .testTag("dashboard_month_pill"),
                            shape = CircleShape,
                            color = tokens.card,
                            border = BorderStroke(1.dp, tokens.border)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CalendarMonth,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = DateUtils.formatShortMonth(state.selectedReferenceMonthMillis),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Icon(
                                    imageVector = Icons.Filled.KeyboardArrowDown,
                                    contentDescription = "Select month",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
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
                        color = tokens.card,
                        border = BorderStroke(1.dp, tokens.border)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (state.settings.darkTheme) Icons.Filled.LightMode else Icons.Filled.DarkMode,
                                contentDescription = stringResource(R.string.cd_theme_toggle),
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(19.dp)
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
                        color = tokens.card,
                        border = BorderStroke(1.dp, tokens.border)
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
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // 2. Clean Date Filters Row (Today, This Week, This Month, This Year, Custom)
        item {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items(
                    listOf(
                        DateFilterRange.TODAY,
                        DateFilterRange.THIS_WEEK,
                        DateFilterRange.THIS_MONTH,
                        DateFilterRange.THIS_YEAR,
                        DateFilterRange.CUSTOM
                    )
                ) { range ->
                    val label = if (range == DateFilterRange.CUSTOM && state.dashboardDateFilter == DateFilterRange.CUSTOM) {
                        val s = state.dashboardCustomStartMillis?.let { DateUtils.formatDate(it, "dd MMM") } ?: "Start"
                        val e = state.dashboardCustomEndMillis?.let { DateUtils.formatDate(it, "dd MMM") } ?: "End"
                        "$s – $e"
                    } else {
                        range.label
                    }
                    FilterChip(
                        selected = state.dashboardDateFilter == range,
                        onClick = {
                            if (range == DateFilterRange.CUSTOM) showCustomRangeDialog = true
                            else onSelectDateFilter(range, null, null)
                        },
                        label = { Text(label) },
                        modifier = Modifier.testTag("dashboard_filter_${range.name.lowercase()}")
                    )
                }
            }
        }

        // 3. Primary Hero Card: Left to Spend, Total Balance, Friends Balance & Budget Progress
        item {
            LeftToSpendHeroCard(
                state = state,
                friendsNetBalance = friendsNetBalance,
                onViewReport = onOpenReports,
                onSetLimit = { showSetLimitDialog = true },
                onOpenUdhar = onOpenUdhar
            )
        }

        // 4. Quick Entry Bar (Smart Entry, Camera Receipt Scan, Microphone Voice AI)
        item {
            QuickEntryBarCard(
                onSmartEntry = { onOpenQuickExpenseMode("manual") },
                onCameraScan = { onOpenQuickExpenseMode("scan") },
                onVoiceEntry = { onOpenQuickExpenseMode("voice") }
            )
        }

        // 5. Monthly Financial Summary & Cash Flow Card (Total Income, Total Expenses, Net Savings)
        item {
            MonthlyCashFlowCard(state = state)
        }

        // 6. Friends & Len-Den Balance Card (Money You Get & Money You Pay)
        item {
            UdharDashboardSummaryCard(
                state = state,
                friendsNetBalance = friendsNetBalance,
                onViewAll = onOpenUdhar
            )
        }

        // 7. Upcoming Recurring Payments
        if (upcomingRules.isNotEmpty()) {
            item {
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
                            Icon(
                                imageVector = Icons.Filled.Repeat,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "Upcoming Payments",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Text(
                            text = "Manage",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onOpenRepeats() }
                                .padding(horizontal = 6.dp, vertical = 4.dp)
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        upcomingRules.forEach { item ->
                            val isIncome = item.rule.type == TransactionType.INCOME.name
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = tokens.pill,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = item.rule.title,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "Due ${DateUtils.formatDate(item.rule.nextDueDateMillis, state.settings.dateFormat.pattern)} • ${item.categoryName}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (item.isOverdue) tokens.negative else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text(
                                        text = (if (isIncome) "+" else "-") + CurrencyFormatter.format(item.rule.amount, currency, false),
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = if (isIncome) tokens.positive else tokens.negative
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 8. Spending by Category (Donut Chart)
        item {
            RupeeFlowCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 22.dp, contentPadding = 16.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Spending by Category",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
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

        // 9. Income Breakdown (when income exists in period)
        if (state.incomeCategoryBreakdown.isNotEmpty()) {
            item {
                RupeeFlowCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 22.dp, contentPadding = 16.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Income Breakdown",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = CurrencyFormatter.format(d.periodIncome, currency, false),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = tokens.positive
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    CategoryHorizontalBarList(
                        items = state.incomeCategoryBreakdown.take(5),
                        currency = currency
                    )
                }
            }
        }

        // 10. Monthly Spending Trends (6-Month Cash Flow Bar Chart)
        if (state.monthlyTrend.isNotEmpty()) {
            item {
                RupeeFlowCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 22.dp, contentPadding = 16.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Monthly Spending Trends",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Reports",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onOpenReports() }
                                .padding(horizontal = 6.dp, vertical = 4.dp)
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    IncomeExpenseBarChart(
                        points = state.monthlyTrend,
                        currency = currency
                    )
                }
            }
        }

        // 11. Recent Transactions Section
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Recent Transactions",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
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
                    subtitle = "Tap the orange (+) button or Quick Entry bar to log your first expense, income, or Len-Den entry.",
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
private fun LeftToSpendHeroCard(
    state: RupeeFlowUiState,
    friendsNetBalance: Double,
    onViewReport: () -> Unit,
    onSetLimit: () -> Unit,
    onOpenUdhar: () -> Unit
) {
    val tokens = RupeeFlowThemeTokens.colors
    val currency = state.settings.currency
    val d = state.dashboard
    val hasBudget = d.overallBudgetLimit > 0.0
    val leftToSpendAmount = if (hasBudget) d.overallBudgetRemaining else d.availableBalance
    val (majorAmount, minorAmount) = CurrencyFormatter.formatSplit(leftToSpendAmount, currency)

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(26.dp),
        colors = CardDefaults.cardColors(containerColor = tokens.card),
        elevation = CardDefaults.cardElevation(defaultElevation = if (tokens.isDark) 0.dp else 2.dp),
        border = BorderStroke(1.dp, tokens.border.copy(alpha = 0.7f))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            tokens.mintHeroAura.copy(alpha = if (tokens.isDark) 0.45f else 0.75f),
                            tokens.card
                        ),
                        radius = 700f
                    )
                )
                .padding(20.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (hasBudget) "LEFT TO SPEND" else "AVAILABLE BALANCE",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    StatusPillBadge(level = d.budgetStatus)
                }

                Spacer(modifier = Modifier.height(6.dp))

                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = majorAmount,
                        style = MaterialTheme.typography.displayMedium.copy(
                            fontSize = 36.sp,
                            fontWeight = FontWeight.ExtraBold
                        ),
                        color = if (leftToSpendAmount < 0) tokens.negative else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = minorAmount,
                        style = MaterialTheme.typography.titleMedium,
                        color = tokens.mutedText,
                        modifier = Modifier.padding(bottom = 5.dp, start = 1.dp)
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Total Balance & Friends Balance Dual Tiles
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(16.dp),
                        color = tokens.pill
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                            Text(
                                text = "Total Balance",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = CurrencyFormatter.format(d.totalBalance, currency, false),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onOpenUdhar() },
                        shape = RoundedCornerShape(16.dp),
                        color = tokens.accentSoft
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                            Text(
                                text = "Friends Balance",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = (if (friendsNetBalance > 0) "+" else "") +
                                    CurrencyFormatter.format(friendsNetBalance, currency, false),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = when {
                                    friendsNetBalance > 0.005 -> tokens.positive
                                    friendsNetBalance < -0.005 -> tokens.negative
                                    else -> MaterialTheme.colorScheme.onSurface
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                if (hasBudget) {
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${CurrencyFormatter.format(d.overallBudgetSpent, currency, false)} of ${CurrencyFormatter.format(d.overallBudgetLimit, currency, false)} budget",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "${d.budgetUtilizationPercent.roundToInt()}% • ${d.daysRemainingInMonth}d left",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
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
                            .height(9.dp)
                            .clip(CircleShape),
                        color = progressColor,
                        trackColor = tokens.pill
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 46.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onViewReport() }
                            .testTag("hero_view_report_button"),
                        shape = RoundedCornerShape(14.dp),
                        color = tokens.pill
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.BarChart,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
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
                            .defaultMinSize(minHeight = 46.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onSetLimit() }
                            .testTag("hero_set_limit_button"),
                        shape = RoundedCornerShape(14.dp),
                        color = tokens.pill
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Tune,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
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
private fun QuickEntryBarCard(
    onSmartEntry: () -> Unit,
    onCameraScan: () -> Unit,
    onVoiceEntry: () -> Unit
) {
    val tokens = RupeeFlowThemeTokens.colors
    RupeeFlowCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 20.dp, contentPadding = 12.dp) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                modifier = Modifier
                    .weight(1.4f)
                    .defaultMinSize(minHeight = 48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onSmartEntry() }
                    .testTag("quick_bar_smart_entry"),
                shape = RoundedCornerShape(14.dp),
                color = tokens.accentSoft
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(19.dp)
                    )
                    Text(
                        text = "Smart Entry",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Surface(
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onCameraScan() }
                    .testTag("quick_bar_camera"),
                shape = RoundedCornerShape(14.dp),
                color = tokens.pill
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.CameraAlt,
                        contentDescription = "Scan receipt",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(19.dp)
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = "Scan",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            Surface(
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onVoiceEntry() }
                    .testTag("quick_bar_voice"),
                shape = RoundedCornerShape(14.dp),
                color = tokens.pill
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Mic,
                        contentDescription = "Voice entry",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(19.dp)
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = "Voice",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@Composable
private fun MonthlyCashFlowCard(state: RupeeFlowUiState) {
    val tokens = RupeeFlowThemeTokens.colors
    val currency = state.settings.currency
    val d = state.dashboard
    val netFlow = d.periodIncome - d.periodExpenses
    val totalVolume = (d.periodIncome + d.periodExpenses).coerceAtLeast(1.0)
    val incomeShare = (d.periodIncome / totalVolume).toFloat().coerceIn(0f, 1f)

    RupeeFlowCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 22.dp, contentPadding = 16.dp) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Cash Flow (${state.dashboardDateFilter.label})",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = (if (netFlow >= 0) "+" else "") + CurrencyFormatter.format(netFlow, currency, false),
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = if (netFlow >= 0) tokens.positive else tokens.negative
            )
        }
        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(14.dp),
                color = tokens.mintSoftSurface
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text("Total Income", style = MaterialTheme.typography.labelSmall, color = tokens.positive)
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = CurrencyFormatter.format(d.periodIncome, currency, false),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = tokens.positive,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Today: ${CurrencyFormatter.format(d.todaysIncome, currency, false)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Surface(
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(14.dp),
                color = tokens.negativeSoft
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text("Total Expenses", style = MaterialTheme.typography.labelSmall, color = tokens.negative)
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = CurrencyFormatter.format(d.periodExpenses, currency, false),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = tokens.negative,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Today: ${CurrencyFormatter.format(d.todaysExpenses, currency, false)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        LinearProgressIndicator(
            progress = { incomeShare },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(CircleShape),
            color = tokens.positive,
            trackColor = if (d.periodExpenses > 0.0) tokens.negative.copy(alpha = 0.65f) else tokens.pill
        )
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Monthly Savings: ${CurrencyFormatter.format(d.monthlySavings, currency, false)}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "Rate: ${d.monthlySavingsRatePercent.roundToInt()}%",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
private fun UdharDashboardSummaryCard(
    state: RupeeFlowUiState,
    friendsNetBalance: Double,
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
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(tokens.accentSoft),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.People,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(19.dp)
                    )
                }
                Column {
                    Text(
                        text = "Len-Den (Friends & Groups)",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${state.udharContacts.size} friends • ${state.groups.size} groups",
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
                        text = "Money You Get",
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
                        text = "${u.contactsYouGetCount} friend(s)",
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
                        text = "Money You Pay",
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
                        text = "${u.contactsYouPayCount} friend(s)",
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
    onDelete: (() -> Unit)? = null
) {
    val tokens = RupeeFlowThemeTokens.colors
    val isIncome = tx.type == TransactionType.INCOME.name
    val amountColor = if (isIncome) tokens.positive else tokens.negative
    val sign = if (isIncome) "+" else "-"

    RupeeFlowCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .testTag("tx_row_${tx.id}"),
        cornerRadius = 18.dp,
        contentPadding = 13.dp
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(if (isIncome) tokens.mintSoftSurface else tokens.accentSoft),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = categoryIconFor(iconName),
                    contentDescription = categoryName,
                    tint = if (isIncome) tokens.positive else MaterialTheme.colorScheme.primary,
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
                Text(
                    text = "$categoryName • $accountName • ${DateUtils.formatDate(tx.dateMillis, datePattern)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "$sign${CurrencyFormatter.format(tx.amount, currency, includeDecimals = false)}",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = amountColor
            )
            if (onDelete != null) {
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier
                        .size(34.dp)
                        .testTag("tx_row_delete_${tx.id}")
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
    var limitText by remember {
        mutableStateOf(if (currentLimit > 0.0) currentLimit.toLong().toString() else "")
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Set Monthly Spending Limit") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Set an overall monthly budget limit to track Left to Spend and receive alerts.",
                    style = MaterialTheme.typography.bodySmall
                )
                OutlinedTextField(
                    value = limitText,
                    onValueChange = { limitText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                    label = { Text("Monthly Limit (${currency.symbol})") },
                    placeholder = { Text("e.g., 30000") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("quick_budget_limit_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amount = limitText.toDoubleOrNull() ?: 0.0
                    if (amount > 0.0) {
                        val entity = existingOverall?.copy(amountLimit = amount)
                            ?: BudgetEntity(
                                name = "Monthly Overall Budget",
                                categoryId = null,
                                amountLimit = amount,
                                periodType = BudgetPeriod.MONTHLY.name
                            )
                        onSave(entity)
                    }
                },
                enabled = (limitText.toDoubleOrNull() ?: 0.0) > 0.0,
                modifier = Modifier.testTag("quick_budget_save_button")
            ) { Text("Save Limit") }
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
        title = { Text("Custom Date Range") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { pickingStart = true },
                    shape = RoundedCornerShape(12.dp),
                    color = RupeeFlowThemeTokens.colors.pill
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("Start Date", style = MaterialTheme.typography.labelSmall)
                        Text(DateUtils.formatDate(startMillis, datePattern), style = MaterialTheme.typography.titleMedium)
                    }
                }
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { pickingEnd = true },
                    shape = RoundedCornerShape(12.dp),
                    color = RupeeFlowThemeTokens.colors.pill
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("End Date", style = MaterialTheme.typography.labelSmall)
                        Text(DateUtils.formatDate(endMillis, datePattern), style = MaterialTheme.typography.titleMedium)
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                val s = minOf(startMillis, endMillis)
                val e = maxOf(startMillis, endMillis)
                onApply(DateUtils.startOfDay(s), DateUtils.endOfDay(e))
            }) { Text("Apply") }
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
