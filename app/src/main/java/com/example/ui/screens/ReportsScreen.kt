package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.People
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
import com.example.data.model.ReportType
import com.example.data.model.TransactionType
import com.example.data.model.UdharTransactionType
import com.example.ui.components.AdMobBannerSection
import com.example.ui.components.CategoryDonutChart
import com.example.ui.components.CategoryHorizontalBarList
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.IncomeExpenseBarChart
import com.example.ui.components.MonthlyTrendLineChart
import com.example.ui.components.RupeeFlowCard
import com.example.ui.components.StatusPillBadge
import com.example.ui.theme.RupeeFlowThemeTokens
import com.example.util.AdMobConfig
import com.example.util.CurrencyFormatter
import com.example.util.DateUtils
import com.example.util.ExportManager
import com.example.util.UdharBalanceStatus
import com.example.viewmodel.CategoryBreakdownItem
import com.example.viewmodel.RupeeFlowUiState
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun ReportsScreen(
    state: RupeeFlowUiState,
    onBack: () -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val tokens = RupeeFlowThemeTokens.colors
    val currency = state.settings.currency
    val datePattern = state.settings.dateFormat.pattern

    var selectedReport by remember { mutableStateOf(ReportType.MONTHLY_EXPENSE) }
    var customStart by remember { mutableLongStateOf(DateUtils.getDateRangeBounds(DateFilterRange.THIS_MONTH).first) }
    var customEnd by remember { mutableLongStateOf(DateUtils.getDateRangeBounds(DateFilterRange.THIS_MONTH).second) }
    var showCustomDialog by remember { mutableStateOf(false) }

    var selectedContactId by remember(state.udharContacts) {
        mutableStateOf(state.udharContacts.firstOrNull()?.contact?.id)
    }
    var selectedGroupId by remember(state.groups) {
        mutableStateOf(state.groups.firstOrNull()?.group?.id)
    }

    val activeRange = when (selectedReport) {
        ReportType.DAILY_TRANSACTION -> DateFilterRange.TODAY
        ReportType.ANNUAL_EXPENSE, ReportType.ANNUAL_INCOME -> DateFilterRange.THIS_YEAR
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

    val reportTransactions = remember(state.allTransactions, rangeStart, rangeEnd, selectedReport) {
        val inRange = state.allTransactions.filter { it.dateMillis in rangeStart..rangeEnd }
        when (selectedReport) {
            ReportType.MONTHLY_EXPENSE, ReportType.ANNUAL_EXPENSE, ReportType.CATEGORY_EXPENSE ->
                inRange.filter { it.type == TransactionType.EXPENSE.name }
            ReportType.MONTHLY_INCOME, ReportType.ANNUAL_INCOME, ReportType.INCOME_SOURCE ->
                inRange.filter { it.type == TransactionType.INCOME.name }
            else -> inRange
        }
    }

    val periodAllTxs = remember(state.allTransactions, rangeStart, rangeEnd) {
        state.allTransactions.filter { it.dateMillis in rangeStart..rangeEnd }
    }
    val reportIncome = remember(periodAllTxs) {
        periodAllTxs.filter { it.type == TransactionType.INCOME.name }.sumOf { it.amount }
    }
    val reportExpense = remember(periodAllTxs) {
        periodAllTxs.filter { it.type == TransactionType.EXPENSE.name }.sumOf { it.amount }
    }
    val reportNetSavings = reportIncome - reportExpense

    val expenseCategoriesBreakdown = remember(periodAllTxs, state.categoryMap) {
        val expTxs = periodAllTxs.filter { it.type == TransactionType.EXPENSE.name }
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

    val incomeSourceBreakdown = remember(periodAllTxs, state.categoryMap) {
        val incTxs = periodAllTxs.filter { it.type == TransactionType.INCOME.name }
        val total = incTxs.sumOf { it.amount }
        if (total <= 0.0) emptyList()
        else incTxs.groupBy { tx ->
            tx.source.trim().ifEmpty { tx.categoryId?.let { state.categoryMap[it]?.name } ?: "Other Income" }
        }.map { (sourceName, list) ->
            val amt = list.sumOf { it.amount }
            CategoryBreakdownItem(
                categoryId = null,
                categoryName = sourceName,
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

    val selectedContact = state.udharContacts.firstOrNull { it.contact.id == selectedContactId }
    val selectedGroup = state.groups.firstOrNull { it.group.id == selectedGroupId }

    fun exportReportPdf() {
        val file = when (selectedReport) {
            ReportType.UDHAR_OUTSTANDING -> ExportManager.generateSummaryTablePdf(
                context = context,
                reportTitle = "Udhar Outstanding Report",
                periodLabel = "Current Balances",
                kpis = listOf(
                    "Receivable" to CurrencyFormatter.format(state.udharSummary.totalOutstandingReceivable, currency),
                    "Payable" to CurrencyFormatter.format(state.udharSummary.totalOutstandingPayable, currency),
                    "Contacts" to state.udharContacts.size.toString()
                ),
                headers = listOf("Contact", "Lent", "Borrowed", "Status", "Balance"),
                rows = state.udharContacts.map { c ->
                    listOf(
                        c.contact.name,
                        CurrencyFormatter.format(c.totalLent, currency, false),
                        CurrencyFormatter.format(c.totalBorrowed, currency, false),
                        c.status.label,
                        CurrencyFormatter.format(abs(c.netBalance), currency, false)
                    )
                },
                datePattern = datePattern
            )

            ReportType.CONTACT_LEDGER -> ExportManager.generateSummaryTablePdf(
                context = context,
                reportTitle = "Contact Ledger — ${selectedContact?.contact?.name ?: "None"}",
                periodLabel = "Full History",
                kpis = listOf(
                    "Lent" to CurrencyFormatter.format(selectedContact?.totalLent ?: 0.0, currency),
                    "Borrowed" to CurrencyFormatter.format(selectedContact?.totalBorrowed ?: 0.0, currency),
                    "Status" to (selectedContact?.status?.label ?: "Settled")
                ),
                headers = listOf("Date", "Type", "Mode", "Notes", "Amount"),
                rows = selectedContact?.transactions.orEmpty().map { tx ->
                    val ut = UdharTransactionType.entries.firstOrNull { it.name == tx.type }?.shortLabel ?: tx.type
                    listOf(
                        DateUtils.formatDate(tx.dateMillis, datePattern),
                        ut,
                        tx.paymentMethod,
                        tx.notes.ifBlank { "-" },
                        CurrencyFormatter.format(tx.amount, currency)
                    )
                },
                datePattern = datePattern
            )

            ReportType.GROUP_SETTLEMENT -> ExportManager.generateSummaryTablePdf(
                context = context,
                reportTitle = "Group Settlement — ${selectedGroup?.group?.name ?: "None"}",
                periodLabel = "${selectedGroup?.members?.size ?: 0} members",
                kpis = listOf(
                    "Total Spent" to CurrencyFormatter.format(selectedGroup?.totalGroupExpense ?: 0.0, currency),
                    "Pending Transfers" to (selectedGroup?.settlements?.size ?: 0).toString(),
                    "Status" to if (selectedGroup?.isFullySettled == true) "Settled" else "Pending"
                ),
                headers = listOf("Member", "Paid", "Share", "Net Balance"),
                rows = selectedGroup?.memberBalances.orEmpty().map { mb ->
                    val status = when {
                        mb.netBalance > 0.005 -> "Gets ${CurrencyFormatter.format(mb.amountToReceive, currency, false)}"
                        mb.netBalance < -0.005 -> "Owes ${CurrencyFormatter.format(mb.amountToPay, currency, false)}"
                        else -> "Settled"
                    }
                    listOf(
                        mb.member.name,
                        CurrencyFormatter.format(mb.totalPaid, currency, false),
                        CurrencyFormatter.format(mb.totalShare, currency, false),
                        status
                    )
                },
                datePattern = datePattern
            )

            ReportType.BUDGET_UTILIZATION -> ExportManager.generateSummaryTablePdf(
                context = context,
                reportTitle = "Budget Utilisation Report",
                periodLabel = periodLabel,
                kpis = listOf(
                    "Budgets" to state.budgets.size.toString(),
                    "Monthly Spent" to CurrencyFormatter.format(state.dashboard.monthlyExpenses, currency),
                    "Remaining" to CurrencyFormatter.format(state.dashboard.overallBudgetRemaining, currency)
                ),
                headers = listOf("Budget", "Category", "Spent", "Limit", "Used %"),
                rows = state.budgets.map { bp ->
                    listOf(
                        bp.budget.name,
                        bp.categoryName,
                        CurrencyFormatter.format(bp.spent, currency, false),
                        CurrencyFormatter.format(bp.budget.amountLimit, currency, false),
                        "${bp.utilizationPercent.roundToInt()}%"
                    )
                },
                datePattern = datePattern
            )

            else -> ExportManager.generatePdfReportFile(
                context = context,
                reportTitle = "${selectedReport.label} Report",
                periodLabel = periodLabel,
                transactions = reportTransactions,
                categoryMap = state.categoryMap,
                accountMap = state.accountMap,
                currency = currency,
                datePattern = datePattern
            )
        }
        ExportManager.shareFile(context, file, "application/pdf", "Share PDF Report")
        onShowMessage("Generated PDF report")
    }

    fun exportReportExcel() {
        val xml = when (selectedReport) {
            ReportType.UDHAR_OUTSTANDING -> ExportManager.generateGenericExcelXml(
                sheetTitle = "Udhar Outstanding",
                kpis = listOf(
                    "Outstanding Receivable" to CurrencyFormatter.format(state.udharSummary.totalOutstandingReceivable, currency),
                    "Outstanding Payable" to CurrencyFormatter.format(state.udharSummary.totalOutstandingPayable, currency)
                ),
                headers = listOf("Contact", "Phone", "Total Lent", "Received", "Borrowed", "Paid Back", "Status", "Balance"),
                rows = state.udharContacts.map { c ->
                    listOf(c.contact.name, c.contact.phoneNumber, c.totalLent.toString(), c.totalReceived.toString(), c.totalBorrowed.toString(), c.totalPaid.toString(), c.status.label, abs(c.netBalance).toString())
                },
                datePattern = datePattern
            )
            ReportType.CONTACT_LEDGER -> ExportManager.generateGenericExcelXml(
                sheetTitle = "Contact Ledger - ${selectedContact?.contact?.name ?: "None"}",
                kpis = listOf("Status" to (selectedContact?.status?.label ?: "Settled")),
                headers = listOf("Date", "Type", "Mode", "Amount", "Notes"),
                rows = selectedContact?.transactions.orEmpty().map { tx ->
                    listOf(DateUtils.formatDate(tx.dateMillis, datePattern), tx.type, tx.paymentMethod, tx.amount.toString(), tx.notes)
                },
                datePattern = datePattern
            )
            ReportType.GROUP_SETTLEMENT -> ExportManager.generateGenericExcelXml(
                sheetTitle = "Group Settlement - ${selectedGroup?.group?.name ?: "None"}",
                kpis = listOf("Total Group Expense" to CurrencyFormatter.format(selectedGroup?.totalGroupExpense ?: 0.0, currency)),
                headers = listOf("Member", "Total Paid", "Total Share", "Net Balance"),
                rows = selectedGroup?.memberBalances.orEmpty().map { mb ->
                    listOf(mb.member.name, mb.totalPaid.toString(), mb.totalShare.toString(), mb.netBalance.toString())
                },
                datePattern = datePattern
            )
            ReportType.BUDGET_UTILIZATION -> ExportManager.generateGenericExcelXml(
                sheetTitle = "Budget Utilisation",
                kpis = listOf("Active Budgets" to state.budgets.size.toString()),
                headers = listOf("Budget", "Category", "Period", "Spent", "Limit", "Remaining", "Used %"),
                rows = state.budgets.map { bp ->
                    listOf(bp.budget.name, bp.categoryName, bp.budget.periodType, bp.spent.toString(), bp.budget.amountLimit.toString(), bp.remaining.toString(), "${bp.utilizationPercent.roundToInt()}%")
                },
                datePattern = datePattern
            )
            else -> ExportManager.generateExcelSpreadsheetXml(
                reportTitle = "${selectedReport.label} ($periodLabel)",
                transactions = reportTransactions,
                categoryMap = state.categoryMap,
                accountMap = state.accountMap,
                currency = currency,
                datePattern = datePattern
            )
        }
        val file = ExportManager.writeTextExportFile(context, "HisabKhataAI_${selectedReport.name}_${System.currentTimeMillis()}.xls", xml)
        ExportManager.shareFile(context, file, "application/vnd.ms-excel", "Share Excel Report")
        onShowMessage("Generated Excel (.xls) report")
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
        // Header with Back button
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .clickable { onBack() }
                        .testTag("reports_back_button"),
                    shape = CircleShape,
                    color = tokens.pill
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", modifier = Modifier.size(20.dp))
                    }
                }
                Column {
                    Text(
                        text = "Reports & Analytics",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "${selectedReport.label} • $periodLabel",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // All 11 Report Types + Custom Range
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

        // Export Bar (PDF | Excel | CSV)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ExportPillButton(
                    label = "PDF",
                    icon = Icons.Filled.PictureAsPdf,
                    onClick = { exportReportPdf() },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("export_pdf_button")
                )
                ExportPillButton(
                    label = "Excel",
                    icon = Icons.Filled.TableChart,
                    onClick = { exportReportExcel() },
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
                        val file = ExportManager.writeTextExportFile(context, "HisabKhataAI_${selectedReport.name}_${System.currentTimeMillis()}.csv", csv)
                        ExportManager.shareFile(context, file, "text/csv", "Share CSV Report")
                        onShowMessage("Generated CSV report")
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("export_csv_button")
                )
            }
        }

        // KPI Row for transaction-based reports
        if (selectedReport !in listOf(ReportType.UDHAR_OUTSTANDING, ReportType.CONTACT_LEDGER, ReportType.GROUP_SETTLEMENT)) {
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    RupeeFlowCard(modifier = Modifier.weight(1f), cornerRadius = 16.dp, contentPadding = 12.dp) {
                        Text("Income", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(CurrencyFormatter.format(reportIncome, currency, false), style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = tokens.positive, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    RupeeFlowCard(modifier = Modifier.weight(1f), cornerRadius = 16.dp, contentPadding = 12.dp) {
                        Text("Expense", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(CurrencyFormatter.format(reportExpense, currency, false), style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = tokens.negative, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    RupeeFlowCard(modifier = Modifier.weight(1f), cornerRadius = 16.dp, contentPadding = 12.dp) {
                        Text("Net", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(CurrencyFormatter.format(reportNetSavings, currency, false), style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = if (reportNetSavings >= 0) tokens.positive else tokens.negative, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }

        // Dynamic Report Content
        when (selectedReport) {
            ReportType.MONTHLY_INCOME, ReportType.ANNUAL_INCOME, ReportType.INCOME_SOURCE -> {
                item {
                    RupeeFlowCard(modifier = Modifier.fillMaxWidth()) {
                        Text("Income Source Breakdown", style = MaterialTheme.typography.titleLarge)
                        Spacer(Modifier.height(14.dp))
                        if (incomeSourceBreakdown.isEmpty()) {
                            Text("No income entries recorded for $periodLabel.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        } else {
                            CategoryDonutChart(items = incomeSourceBreakdown, currency = currency)
                            Spacer(Modifier.height(14.dp))
                            CategoryHorizontalBarList(items = incomeSourceBreakdown, currency = currency)
                        }
                    }
                }
                item {
                    RupeeFlowCard(modifier = Modifier.fillMaxWidth()) {
                        Text("6-Month Income vs Expense", style = MaterialTheme.typography.titleLarge)
                        Spacer(Modifier.height(12.dp))
                        IncomeExpenseBarChart(points = state.monthlyTrend, currency = currency)
                    }
                }
            }

            ReportType.UDHAR_OUTSTANDING -> {
                item {
                    val u = state.udharSummary
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        RupeeFlowCard(modifier = Modifier.weight(1f), cornerRadius = 16.dp, contentPadding = 12.dp) {
                            Text("You Will Get", style = MaterialTheme.typography.labelSmall, color = tokens.positive)
                            Text(CurrencyFormatter.format(u.totalOutstandingReceivable, currency), style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = tokens.positive)
                        }
                        RupeeFlowCard(modifier = Modifier.weight(1f), cornerRadius = 16.dp, contentPadding = 12.dp) {
                            Text("You Will Pay", style = MaterialTheme.typography.labelSmall, color = tokens.negative)
                            Text(CurrencyFormatter.format(u.totalOutstandingPayable, currency), style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = tokens.negative)
                        }
                    }
                }
                if (state.udharContacts.isEmpty()) {
                    item {
                        EmptyStateCard(icon = Icons.Filled.People, title = "No Udhar contacts yet", subtitle = "Add friends in Len-Den to view outstanding receivable and payable balances.")
                    }
                } else {
                    items(state.udharContacts, key = { it.contact.id }) { c ->
                        RupeeFlowCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 16.dp, contentPadding = 12.dp) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(c.contact.name, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                    Text("Lent ${CurrencyFormatter.format(c.totalLent, currency, false)} • Borrowed ${CurrencyFormatter.format(c.totalBorrowed, currency, false)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text(
                                    text = if (c.status == UdharBalanceStatus.SETTLED) "Settled" else "${c.status.label} ${CurrencyFormatter.format(abs(c.netBalance), currency, false)}",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = when (c.status) {
                                        UdharBalanceStatus.YOU_GET -> tokens.positive
                                        UdharBalanceStatus.YOU_PAY -> tokens.negative
                                        UdharBalanceStatus.SETTLED -> MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                            }
                        }
                    }
                }
            }

            ReportType.CONTACT_LEDGER -> {
                if (state.udharContacts.isEmpty()) {
                    item {
                        EmptyStateCard(icon = Icons.Filled.People, title = "No contacts available", subtitle = "Add contacts in Len-Den to generate a contact-wise Udhar ledger.")
                    }
                } else {
                    item {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(state.udharContacts, key = { it.contact.id }) { c ->
                                FilterChip(
                                    selected = selectedContactId == c.contact.id,
                                    onClick = { selectedContactId = c.contact.id },
                                    label = { Text(c.contact.name) }
                                )
                            }
                        }
                    }
                    selectedContact?.let { c ->
                        item {
                            RupeeFlowCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 18.dp, contentPadding = 14.dp) {
                                Text("${c.contact.name} — ${c.status.label}", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    "Lent: ${CurrencyFormatter.format(c.totalLent, currency)} • Received: ${CurrencyFormatter.format(c.totalReceived, currency)}\nBorrowed: ${CurrencyFormatter.format(c.totalBorrowed, currency)} • Paid: ${CurrencyFormatter.format(c.totalPaid, currency)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        items(c.transactions, key = { it.id }) { tx ->
                            val ut = UdharTransactionType.entries.firstOrNull { it.name == tx.type } ?: UdharTransactionType.LENT
                            RupeeFlowCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 14.dp, contentPadding = 12.dp) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(ut.label, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                        Text("${DateUtils.formatDate(tx.dateMillis, datePattern)} • ${tx.paymentMethod}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Text(CurrencyFormatter.format(tx.amount, currency), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                }
                            }
                        }
                    }
                }
            }

            ReportType.GROUP_SETTLEMENT -> {
                if (state.groups.isEmpty()) {
                    item {
                        EmptyStateCard(icon = Icons.Filled.Groups, title = "No groups available", subtitle = "Create a group in Len-Den or More → Groups to view settlement reports.")
                    }
                } else {
                    item {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(state.groups, key = { it.group.id }) { g ->
                                FilterChip(
                                    selected = selectedGroupId == g.group.id,
                                    onClick = { selectedGroupId = g.group.id },
                                    label = { Text(g.group.name) }
                                )
                            }
                        }
                    }
                    selectedGroup?.let { gs ->
                        item {
                            RupeeFlowCard(modifier = Modifier.fillMaxWidth()) {
                                Text("${gs.group.name} Summary", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                                Spacer(Modifier.height(6.dp))
                                Text("Total Expense: ${CurrencyFormatter.format(gs.totalGroupExpense, currency)}", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold))
                                Spacer(Modifier.height(10.dp))
                                gs.memberBalances.forEach { mb ->
                                    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("${mb.member.name} (Paid ${CurrencyFormatter.format(mb.totalPaid, currency, false)})", style = MaterialTheme.typography.bodyMedium)
                                        Text(
                                            text = when {
                                                mb.netBalance > 0.005 -> "+${CurrencyFormatter.format(mb.amountToReceive, currency, false)}"
                                                mb.netBalance < -0.005 -> "-${CurrencyFormatter.format(mb.amountToPay, currency, false)}"
                                                else -> "Settled"
                                            },
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = if (mb.netBalance > 0.005) tokens.positive else if (mb.netBalance < -0.005) tokens.negative else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                if (gs.settlements.isNotEmpty()) {
                                    Spacer(Modifier.height(10.dp))
                                    Text("Recommended Settlements", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                                    gs.settlements.forEach { s ->
                                        Text("• ${s.fromMember.name} pays ${s.toMember.name} ${CurrencyFormatter.format(s.amount, currency)}", style = MaterialTheme.typography.bodyMedium, color = tokens.positive)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            ReportType.BUDGET_UTILIZATION -> {
                item {
                    if (state.budgets.isEmpty()) {
                        EmptyStateCard(icon = Icons.Filled.BarChart, title = "No budgets configured", subtitle = "Add budgets in More → Budget Settings to track budget utilisation here.")
                    } else {
                        RupeeFlowCard(modifier = Modifier.fillMaxWidth()) {
                            Text("Budget Utilisation", style = MaterialTheme.typography.titleLarge)
                            Spacer(Modifier.height(12.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                                state.budgets.forEach { bp ->
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                            Text(bp.budget.name, style = MaterialTheme.typography.titleSmall)
                                            StatusPillBadge(level = bp.alertLevel)
                                        }
                                        LinearProgressIndicator(
                                            progress = { (bp.utilizationPercent / 100f).coerceIn(0f, 1f) },
                                            modifier = Modifier.fillMaxWidth().height(8.dp).clip(CircleShape),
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

            else -> {
                // Monthly Expense, Annual Expense, Category-wise Expense, Daily Transactions, Custom Range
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
                        Text("Monthly Savings Trend", style = MaterialTheme.typography.titleLarge)
                        Spacer(Modifier.height(12.dp))
                        MonthlyTrendLineChart(points = state.monthlyTrend, currency = currency)
                    }
                }
            }
        }
        }

        AdMobBannerSection(
            adUnitId = AdMobConfig.RESULT_SCREEN_BANNER_ID,
            testTag = "result_screen_banner_ad"
        )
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
