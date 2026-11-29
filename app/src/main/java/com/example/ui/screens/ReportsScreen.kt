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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.DateFilterRange
import com.example.data.model.PaymentMethod
import com.example.data.model.ReportType
import com.example.data.model.TransactionType
import com.example.ui.components.CategoryDonutChart
import com.example.ui.components.CategoryHorizontalBarList
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.IncomeExpenseBarChart
import com.example.ui.components.MonthlyTrendLineChart
import com.example.ui.components.RupeeFlowCard
import com.example.ui.components.StatusPillBadge
import com.example.ui.theme.RupeeFlowThemeTokens
import com.example.util.CurrencyFormatter
import com.example.util.DateUtils
import com.example.util.ExportManager
import com.example.viewmodel.CategoryBreakdownItem
import com.example.viewmodel.RupeeFlowUiState
import kotlin.math.roundToInt

@Composable
fun ReportsScreen(
    state: RupeeFlowUiState,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val tokens = RupeeFlowThemeTokens.colors
    val currency = state.settings.currency
    val datePattern = state.settings.dateFormat.pattern

    var selectedReport by remember { mutableStateOf(ReportType.MONTHLY) }
    var customStart by remember { mutableLongStateOf(DateUtils.getDateRangeBounds(DateFilterRange.THIS_MONTH).first) }
    var customEnd by remember { mutableLongStateOf(DateUtils.getDateRangeBounds(DateFilterRange.THIS_MONTH).second) }
    var showCustomDialog by remember { mutableStateOf(false) }

    val activeRange = when (selectedReport) {
        ReportType.DAILY -> DateFilterRange.TODAY
        ReportType.WEEKLY -> DateFilterRange.THIS_WEEK
        ReportType.YEARLY -> DateFilterRange.THIS_YEAR
        ReportType.CUSTOM -> DateFilterRange.CUSTOM
        else -> DateFilterRange.THIS_MONTH
    }

    val (rangeStart, rangeEnd) = remember(activeRange, state.selectedReferenceMonthMillis, customStart, customEnd, state.settings.financialYearStart) {
        DateUtils.getDateRangeBounds(
            filter = activeRange,
            referenceMillis = state.selectedReferenceMonthMillis,
            customStart = customStart,
            customEnd = customEnd,
            fyStart = state.settings.financialYearStart
        )
    }

    val reportTransactions = remember(state.allTransactions, rangeStart, rangeEnd) {
        state.allTransactions.filter { it.dateMillis in rangeStart..rangeEnd }
    }

    // Strict rule: Transfers are NEVER included in Income or Expense totals!
    val reportIncome = remember(reportTransactions) {
        reportTransactions.filter { it.type == TransactionType.INCOME.name }.sumOf { it.amount }
    }
    val reportExpense = remember(reportTransactions) {
        reportTransactions.filter { it.type == TransactionType.EXPENSE.name }.sumOf { it.amount }
    }
    val reportNetSavings = reportIncome - reportExpense
    val reportSavingsRate = if (reportIncome > 0.0) ((reportNetSavings / reportIncome) * 100.0).toFloat() else 0f

    val expenseCategoriesBreakdown = remember(reportTransactions, state.categoryMap) {
        val expTxs = reportTransactions.filter { it.type == TransactionType.EXPENSE.name }
        val total = expTxs.sumOf { it.amount }
        if (total <= 0.0) emptyList()
        else expTxs.groupBy { it.categoryId }.map { (id, list) ->
            val cat = id?.let { state.categoryMap[it] }
            val amt = list.sumOf { it.amount }
            CategoryBreakdownItem(
                categoryId = id,
                categoryName = cat?.name ?: "Other",
                iconName = cat?.iconName ?: "Category",
                colorHex = cat?.colorHex ?: 0xFF006B3E,
                amount = amt,
                percentage = ((amt / total) * 100.0).toFloat(),
                transactionCount = list.size
            )
        }.sortedByDescending { it.amount }
    }

    val incomeCategoriesBreakdown = remember(reportTransactions, state.categoryMap) {
        val incTxs = reportTransactions.filter { it.type == TransactionType.INCOME.name }
        val total = incTxs.sumOf { it.amount }
        if (total <= 0.0) emptyList()
        else incTxs.groupBy { it.categoryId }.map { (id, list) ->
            val cat = id?.let { state.categoryMap[it] }
            val amt = list.sumOf { it.amount }
            CategoryBreakdownItem(
                categoryId = id,
                categoryName = cat?.name ?: "Other Income",
                iconName = cat?.iconName ?: "Payments",
                colorHex = cat?.colorHex ?: 0xFF006B3E,
                amount = amt,
                percentage = ((amt / total) * 100.0).toFloat(),
                transactionCount = list.size
            )
        }.sortedByDescending { it.amount }
    }

    val paymentMethodBreakdown = remember(reportTransactions) {
        val nonTransfer = reportTransactions.filter { it.type == TransactionType.EXPENSE.name }
        val total = nonTransfer.sumOf { it.amount }.coerceAtLeast(0.01)
        nonTransfer.groupBy { it.paymentMethod }.map { (pm, list) ->
            val amt = list.sumOf { it.amount }
            val label = PaymentMethod.entries.firstOrNull { it.name == pm }?.label ?: pm
            CategoryBreakdownItem(
                categoryId = null,
                categoryName = label,
                iconName = "Payments",
                colorHex = 0xFF006B3E,
                amount = amt,
                percentage = ((amt / total) * 100.0).toFloat(),
                transactionCount = list.size
            )
        }.sortedByDescending { it.amount }
    }

    val periodLabel = when (activeRange) {
        DateFilterRange.THIS_MONTH -> DateUtils.formatMonthYear(state.selectedReferenceMonthMillis)
        DateFilterRange.CUSTOM -> "${DateUtils.formatDate(rangeStart, datePattern)} – ${DateUtils.formatDate(rangeEnd, datePattern)}"
        else -> activeRange.label
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(tokens.canvas),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Title & Period
        item {
            Column {
                Text(
                    text = "Reports & Analytics",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "${selectedReport.label} Report • $periodLabel",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Report Selector Chips (All 12 Report Types from Section 8)
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(ReportType.entries) { rt ->
                    FilterChip(
                        selected = selectedReport == rt,
                        onClick = {
                            selectedReport = rt
                            if (rt == ReportType.CUSTOM) showCustomDialog = true
                        },
                        label = { Text(rt.label) },
                        modifier = Modifier.testTag("report_chip_${rt.name.lowercase()}")
                    )
                }
            }
        }

        // Export Bar (PDF | Excel | CSV — Real Functional Export!)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ExportPillButton(
                    label = "PDF",
                    icon = Icons.Filled.PictureAsPdf,
                    onClick = {
                        val file = ExportManager.generatePdfReportFile(
                            context = context,
                            reportTitle = "${selectedReport.label} Report",
                            periodLabel = periodLabel,
                            transactions = reportTransactions,
                            categoryMap = state.categoryMap,
                            accountMap = state.accountMap,
                            currency = currency,
                            datePattern = datePattern
                        )
                        ExportManager.shareFile(context, file, "application/pdf", "Share PDF Financial Report")
                        onShowMessage("Generated print-friendly PDF report")
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("export_pdf_button")
                )
                ExportPillButton(
                    label = "Excel",
                    icon = Icons.Filled.TableChart,
                    onClick = {
                        val xml = ExportManager.generateExcelSpreadsheetXml(
                            reportTitle = "${selectedReport.label} Report ($periodLabel)",
                            transactions = reportTransactions,
                            categoryMap = state.categoryMap,
                            accountMap = state.accountMap,
                            currency = currency,
                            datePattern = datePattern
                        )
                        val file = ExportManager.writeTextExportFile(
                            context,
                            "HisabKhataAI_${selectedReport.name}_${System.currentTimeMillis()}.xls",
                            xml
                        )
                        ExportManager.shareFile(context, file, "application/vnd.ms-excel", "Share Excel Report")
                        onShowMessage("Generated Excel (.xls) workbook")
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("export_excel_button")
                )
                ExportPillButton(
                    label = "CSV",
                    icon = Icons.Filled.Description,
                    onClick = {
                        val csv = ExportManager.generateCsvContent(
                            transactions = reportTransactions,
                            categoryMap = state.categoryMap,
                            accountMap = state.accountMap,
                            datePattern = datePattern
                        )
                        val file = ExportManager.writeTextExportFile(
                            context,
                            "HisabKhataAI_${selectedReport.name}_${System.currentTimeMillis()}.csv",
                            csv
                        )
                        ExportManager.shareFile(context, file, "text/csv", "Share CSV Report")
                        onShowMessage("Generated CSV export (${reportTransactions.size} rows)")
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("export_csv_button")
                )
            }
        }

        // KPI Summary Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                RupeeFlowCard(modifier = Modifier.weight(1f), cornerRadius = 16.dp, contentPadding = 12.dp) {
                    Text("Income", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        CurrencyFormatter.format(reportIncome, currency, false),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = tokens.positive,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                RupeeFlowCard(modifier = Modifier.weight(1f), cornerRadius = 16.dp, contentPadding = 12.dp) {
                    Text("Expense", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        CurrencyFormatter.format(reportExpense, currency, false),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = tokens.negative,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                RupeeFlowCard(modifier = Modifier.weight(1f), cornerRadius = 16.dp, contentPadding = 12.dp) {
                    Text("Savings", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        CurrencyFormatter.format(reportNetSavings, currency, false),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = if (reportNetSavings >= 0) tokens.positive else tokens.negative,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Dynamic Report Body
        when (selectedReport) {
            ReportType.INCOME -> {
                item {
                    RupeeFlowCard(modifier = Modifier.fillMaxWidth()) {
                        Text("Income Breakdown", style = MaterialTheme.typography.titleLarge)
                        Spacer(Modifier.height(14.dp))
                        if (incomeCategoriesBreakdown.isEmpty()) {
                            Text("No income entries in this period.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        } else {
                            CategoryDonutChart(items = incomeCategoriesBreakdown, currency = currency)
                            Spacer(Modifier.height(16.dp))
                            CategoryHorizontalBarList(items = incomeCategoriesBreakdown, currency = currency)
                        }
                    }
                }
            }

            ReportType.ACCOUNT_WISE -> {
                item {
                    RupeeFlowCard(modifier = Modifier.fillMaxWidth()) {
                        Text("Account-wise Performance", style = MaterialTheme.typography.titleLarge)
                        Spacer(Modifier.height(12.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            state.accounts.forEach { acc ->
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = tokens.pill,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text(acc.account.name, style = MaterialTheme.typography.titleSmall)
                                            Text(
                                                CurrencyFormatter.format(acc.currentBalance, currency),
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text("Income: ${CurrencyFormatter.format(acc.totalIncome, currency)}", style = MaterialTheme.typography.bodySmall, color = tokens.positive)
                                            Text("Expense: ${CurrencyFormatter.format(acc.totalExpense, currency)}", style = MaterialTheme.typography.bodySmall, color = tokens.negative)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            ReportType.BUDGET_PERFORMANCE -> {
                item {
                    if (state.budgets.isEmpty()) {
                        EmptyStateCard(
                            icon = Icons.Filled.BarChart,
                            title = "No budgets to analyze",
                            subtitle = "Create budgets in the Plan tab to view budget utilization performance here."
                        )
                    } else {
                        RupeeFlowCard(modifier = Modifier.fillMaxWidth()) {
                            Text("Budget Performance", style = MaterialTheme.typography.titleLarge)
                            Spacer(Modifier.height(12.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                                state.budgets.forEach { bp ->
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(bp.budget.name, style = MaterialTheme.typography.titleSmall)
                                            StatusPillBadge(level = bp.alertLevel)
                                        }
                                        LinearProgressIndicator(
                                            progress = { (bp.utilizationPercent / 100f).coerceIn(0f, 1f) },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(8.dp)
                                                .clip(CircleShape),
                                            color = if (bp.utilizationPercent >= 90f) tokens.negative else MaterialTheme.colorScheme.primary,
                                            trackColor = tokens.pill
                                        )
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text("Spent ${CurrencyFormatter.format(bp.spent, currency)}", style = MaterialTheme.typography.bodySmall)
                                            Text("Limit ${CurrencyFormatter.format(bp.budget.amountLimit, currency)} (${bp.utilizationPercent.roundToInt()}%)", style = MaterialTheme.typography.bodySmall)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            ReportType.PAYMENT_METHOD -> {
                item {
                    RupeeFlowCard(modifier = Modifier.fillMaxWidth()) {
                        Text("Spending by Payment Method", style = MaterialTheme.typography.titleLarge)
                        Spacer(Modifier.height(14.dp))
                        if (paymentMethodBreakdown.isEmpty()) {
                            Text("No expenses recorded in this period.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        } else {
                            CategoryDonutChart(items = paymentMethodBreakdown, currency = currency)
                            Spacer(Modifier.height(14.dp))
                            CategoryHorizontalBarList(items = paymentMethodBreakdown, currency = currency)
                        }
                    }
                }
            }

            ReportType.SAVINGS -> {
                item {
                    RupeeFlowCard(modifier = Modifier.fillMaxWidth()) {
                        Text("Savings Performance", style = MaterialTheme.typography.titleLarge)
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "Savings Rate: ${reportSavingsRate.roundToInt()}%",
                            style = MaterialTheme.typography.headlineSmall,
                            color = if (reportSavingsRate >= 0f) tokens.positive else tokens.negative
                        )
                        Spacer(Modifier.height(14.dp))
                        MonthlyTrendLineChart(points = state.monthlyTrend, currency = currency)
                    }
                }
            }

            else -> {
                // Monthly, Daily, Weekly, Yearly, Category-wise, Expense vs Income, Custom
                item {
                    RupeeFlowCard(modifier = Modifier.fillMaxWidth()) {
                        Text("Category-wise Expense Breakdown", style = MaterialTheme.typography.titleLarge)
                        Spacer(Modifier.height(14.dp))
                        if (expenseCategoriesBreakdown.isEmpty()) {
                            Text("No expenses recorded for $periodLabel.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        } else {
                            CategoryDonutChart(items = expenseCategoriesBreakdown, currency = currency)
                            Spacer(Modifier.height(16.dp))
                            CategoryHorizontalBarList(items = expenseCategoriesBreakdown, currency = currency)
                        }
                    }
                }

                item {
                    RupeeFlowCard(modifier = Modifier.fillMaxWidth()) {
                        Text("Income vs Expense Comparison", style = MaterialTheme.typography.titleLarge)
                        Spacer(Modifier.height(12.dp))
                        IncomeExpenseBarChart(points = state.monthlyTrend, currency = currency)
                    }
                }

                item {
                    RupeeFlowCard(modifier = Modifier.fillMaxWidth()) {
                        Text("Monthly Financial Trend", style = MaterialTheme.typography.titleLarge)
                        Spacer(Modifier.height(12.dp))
                        MonthlyTrendLineChart(points = state.monthlyTrend, currency = currency)
                    }
                }
            }
        }
    }

    if (showCustomDialog) {
        CustomDateRangeDialog(
            initialStart = customStart,
            initialEnd = customEnd,
            datePattern = datePattern,
            onApply = { s, e ->
                customStart = s
                customEnd = e
                showCustomDialog = false
            },
            onDismiss = { showCustomDialog = false }
        )
    }
}

@Composable
private fun ExportPillButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = RupeeFlowThemeTokens.colors
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable { onClick() },
        shape = RoundedCornerShape(14.dp),
        color = tokens.card
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(label, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
        }
    }
}
