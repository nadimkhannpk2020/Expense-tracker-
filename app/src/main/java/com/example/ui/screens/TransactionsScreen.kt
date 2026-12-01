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
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Sort
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.example.data.local.TransactionEntity
import com.example.data.model.DateFilterRange
import com.example.data.model.PaymentMethod
import com.example.data.model.SortOption
import com.example.data.model.TransactionType
import com.example.data.model.UdharTransactionType
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.RupeeFlowCard
import com.example.ui.components.categoryIconFor
import com.example.ui.theme.RupeeFlowThemeTokens
import com.example.util.CurrencyFormatter
import com.example.util.DateUtils
import com.example.util.ExportManager
import com.example.viewmodel.LedgerFilterState
import com.example.viewmodel.RupeeFlowUiState
import java.util.Locale

private const val PAGE_SIZE = 15

private enum class LedgerRegisterTab(val id: String, val label: String) {
    ALL("ALL", "All Transactions"),
    EXPENSE("EXPENSE", "Expense Register"),
    INCOME("INCOME", "Income Register"),
    UDHAR("UDHAR", "Udhar Register"),
    GROUPS("GROUPS", "Group Transactions"),
    RECURRING("RECURRING", "Recurring")
}

@Composable
fun TransactionsScreen(
    state: RupeeFlowUiState,
    filteredTransactions: List<TransactionEntity>,
    onBack: () -> Unit,
    onUpdateFilter: ((LedgerFilterState) -> LedgerFilterState) -> Unit,
    onAddTransaction: (String) -> Unit,
    onEditTransaction: (TransactionEntity) -> Unit,
    onDuplicateTransaction: (TransactionEntity) -> Unit,
    onDeleteTransaction: (Long) -> Unit,
    onDeleteUdharTransaction: (Long) -> Unit,
    onDeleteGroupExpense: (Long) -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val tokens = RupeeFlowThemeTokens.colors
    val currency = state.settings.currency
    val datePattern = state.settings.dateFormat.pattern
    val filter = state.ledgerFilter

    val activeTab = remember(filter.typeFilter) {
        LedgerRegisterTab.entries.firstOrNull { it.id == (filter.typeFilter ?: "ALL") } ?: LedgerRegisterTab.ALL
    }

    var currentPage by remember(filteredTransactions.size, filter) { mutableIntStateOf(0) }
    var showSortMenu by remember { mutableStateOf(false) }
    var showExportMenu by remember { mutableStateOf(false) }
    var showAdvancedFilters by remember { mutableStateOf(false) }
    var showCustomDateDialog by remember { mutableStateOf(false) }
    var deletingTx by remember { mutableStateOf<TransactionEntity?>(null) }

    val (rangeStart, rangeEnd) = remember(filter.dateRange, state.selectedReferenceMonthMillis, filter.customStartMillis, filter.customEndMillis, state.settings.financialYearStart) {
        DateUtils.getDateRangeBounds(
            filter = filter.dateRange,
            referenceMillis = state.selectedReferenceMonthMillis,
            customStart = filter.customStartMillis,
            customEnd = filter.customEndMillis,
            fyStart = state.settings.financialYearStart
        )
    }

    val contactNameMap = remember(state.udharContacts) {
        state.udharContacts.associate { it.contact.id to it.contact.name }
    }

    val filteredUdhar = remember(state.udharTransactions, rangeStart, rangeEnd, filter.searchQuery, filter.sortOption, contactNameMap) {
        val q = filter.searchQuery.trim().lowercase(Locale.getDefault())
        val base = state.udharTransactions.filter { tx ->
            if (tx.dateMillis !in rangeStart..rangeEnd) return@filter false
            if (q.isNotEmpty()) {
                val cName = contactNameMap[tx.contactId].orEmpty().lowercase(Locale.getDefault())
                val match = cName.contains(q) || tx.notes.lowercase(Locale.getDefault()).contains(q) || tx.type.lowercase(Locale.getDefault()).contains(q)
                if (!match) return@filter false
            }
            true
        }
        when (filter.sortOption) {
            SortOption.DATE_DESC -> base.sortedByDescending { it.dateMillis }
            SortOption.DATE_ASC -> base.sortedBy { it.dateMillis }
            SortOption.AMOUNT_DESC -> base.sortedByDescending { it.amount }
            SortOption.AMOUNT_ASC -> base.sortedBy { it.amount }
        }
    }

    val filteredGroupExpenses = remember(state.groups, rangeStart, rangeEnd, filter.searchQuery, filter.sortOption) {
        val q = filter.searchQuery.trim().lowercase(Locale.getDefault())
        val flat = state.groups.flatMap { gs ->
            gs.expenses.map { item -> gs.group.name to item }
        }.filter { (groupName, item) ->
            if (item.expense.dateMillis !in rangeStart..rangeEnd) return@filter false
            if (q.isNotEmpty()) {
                val match = groupName.lowercase(Locale.getDefault()).contains(q) ||
                    item.expense.title.lowercase(Locale.getDefault()).contains(q) ||
                    item.paidByName.lowercase(Locale.getDefault()).contains(q)
                if (!match) return@filter false
            }
            true
        }
        when (filter.sortOption) {
            SortOption.DATE_DESC -> flat.sortedByDescending { it.second.expense.dateMillis }
            SortOption.DATE_ASC -> flat.sortedBy { it.second.expense.dateMillis }
            SortOption.AMOUNT_DESC -> flat.sortedByDescending { it.second.expense.amount }
            SortOption.AMOUNT_ASC -> flat.sortedBy { it.second.expense.amount }
        }
    }

    val totalPages = ((filteredTransactions.size + PAGE_SIZE - 1) / PAGE_SIZE).coerceAtLeast(1)
    val safePage = currentPage.coerceIn(0, totalPages - 1)
    val pagedItems = remember(filteredTransactions, safePage) {
        filteredTransactions.drop(safePage * PAGE_SIZE).take(PAGE_SIZE)
    }

    val filteredIncome = remember(filteredTransactions) {
        filteredTransactions.filter { it.type == TransactionType.INCOME.name }.sumOf { it.amount }
    }
    val filteredExpense = remember(filteredTransactions) {
        filteredTransactions.filter { it.type == TransactionType.EXPENSE.name }.sumOf { it.amount }
    }

    // Chronological running balance map starting from total opening balances
    val runningBalanceByTxId = remember(state.allTransactions, state.accounts) {
        var running = state.accounts.sumOf { it.account.openingBalance }
        val result = HashMap<Long, Double>(state.allTransactions.size)
        state.allTransactions
            .sortedWith(compareBy<TransactionEntity> { it.dateMillis }.thenBy { it.id })
            .forEach { t ->
                when (t.type) {
                    TransactionType.INCOME.name -> running += t.amount
                    TransactionType.EXPENSE.name -> running -= t.amount
                }
                result[t.id] = running
            }
        result
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(tokens.canvas),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 116.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header with Back, Sort & Export
        item {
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
                    Surface(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .clickable { onBack() }
                            .testTag("ledger_back_button"),
                        shape = CircleShape,
                        color = tokens.pill
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", modifier = Modifier.size(20.dp))
                        }
                    }
                    Column {
                        Text(
                            text = "Ledger",
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        val countText = when (activeTab) {
                            LedgerRegisterTab.UDHAR -> "${filteredUdhar.size} Udhar entries"
                            LedgerRegisterTab.GROUPS -> "${filteredGroupExpenses.size} group entries"
                            else -> "${filteredTransactions.size} matching entries"
                        }
                        Text(
                            text = countText,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box {
                        Surface(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .clickable { showSortMenu = true }
                                .testTag("ledger_sort_button"),
                            shape = CircleShape,
                            color = tokens.pill
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Filled.Sort, contentDescription = "Sort", modifier = Modifier.size(20.dp))
                            }
                        }
                        DropdownMenu(expanded = showSortMenu, onDismissRequest = { showSortMenu = false }) {
                            SortOption.entries.forEach { opt ->
                                DropdownMenuItem(
                                    text = {
                                        Text(opt.label, fontWeight = if (filter.sortOption == opt) FontWeight.Bold else FontWeight.Normal)
                                    },
                                    onClick = {
                                        onUpdateFilter { it.copy(sortOption = opt) }
                                        showSortMenu = false
                                    }
                                )
                            }
                        }
                    }

                    Box {
                        Surface(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .clickable { showExportMenu = true }
                                .testTag("ledger_export_button"),
                            shape = CircleShape,
                            color = tokens.mintChipBg
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Filled.Download, contentDescription = "Export ledger", tint = tokens.positive, modifier = Modifier.size(20.dp))
                            }
                        }
                        DropdownMenu(expanded = showExportMenu, onDismissRequest = { showExportMenu = false }) {
                            DropdownMenuItem(
                                text = { Text("Export PDF") },
                                onClick = {
                                    showExportMenu = false
                                    val pdf = when (activeTab) {
                                        LedgerRegisterTab.UDHAR -> ExportManager.generateSummaryTablePdf(
                                            context = context,
                                            reportTitle = "Udhar Register",
                                            periodLabel = filter.dateRange.label,
                                            kpis = listOf(
                                                "Receivable" to CurrencyFormatter.format(state.udharSummary.totalOutstandingReceivable, currency),
                                                "Payable" to CurrencyFormatter.format(state.udharSummary.totalOutstandingPayable, currency),
                                                "Entries" to filteredUdhar.size.toString()
                                            ),
                                            headers = listOf("Date", "Contact", "Type", "Mode", "Amount"),
                                            rows = filteredUdhar.map { tx ->
                                                val ut = UdharTransactionType.entries.firstOrNull { it.name == tx.type }?.shortLabel ?: tx.type
                                                listOf(
                                                    DateUtils.formatDate(tx.dateMillis, datePattern),
                                                    contactNameMap[tx.contactId] ?: "Contact",
                                                    ut,
                                                    tx.paymentMethod,
                                                    CurrencyFormatter.format(tx.amount, currency)
                                                )
                                            },
                                            datePattern = datePattern
                                        )
                                        LedgerRegisterTab.GROUPS -> ExportManager.generateSummaryTablePdf(
                                            context = context,
                                            reportTitle = "Group Transactions Register",
                                            periodLabel = filter.dateRange.label,
                                            kpis = listOf(
                                                "Groups" to state.groups.size.toString(),
                                                "Entries" to filteredGroupExpenses.size.toString(),
                                                "Total" to CurrencyFormatter.format(filteredGroupExpenses.sumOf { it.second.expense.amount }, currency)
                                            ),
                                            headers = listOf("Date", "Group", "Title", "Paid By", "Amount"),
                                            rows = filteredGroupExpenses.map { (gName, item) ->
                                                listOf(
                                                    DateUtils.formatDate(item.expense.dateMillis, datePattern),
                                                    gName,
                                                    item.expense.title,
                                                    item.paidByName,
                                                    CurrencyFormatter.format(item.expense.amount, currency)
                                                )
                                            },
                                            datePattern = datePattern
                                        )
                                        else -> ExportManager.generatePdfReportFile(
                                            context,
                                            activeTab.label,
                                            filter.dateRange.label,
                                            filteredTransactions,
                                            state.categoryMap,
                                            state.accountMap,
                                            currency,
                                            datePattern
                                        )
                                    }
                                    ExportManager.shareFile(context, pdf, "application/pdf", "Export Ledger PDF")
                                    onShowMessage("Ledger PDF exported")
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Export Excel (.xls)") },
                                onClick = {
                                    showExportMenu = false
                                    val xml = when (activeTab) {
                                        LedgerRegisterTab.UDHAR -> ExportManager.generateGenericExcelXml(
                                            sheetTitle = "Udhar Register",
                                            kpis = listOf("Entries" to filteredUdhar.size.toString()),
                                            headers = listOf("Date", "Contact", "Type", "Mode", "Amount", "Notes"),
                                            rows = filteredUdhar.map { tx ->
                                                listOf(
                                                    DateUtils.formatDate(tx.dateMillis, datePattern),
                                                    contactNameMap[tx.contactId] ?: "Contact",
                                                    tx.type,
                                                    tx.paymentMethod,
                                                    tx.amount.toString(),
                                                    tx.notes
                                                )
                                            },
                                            datePattern = datePattern
                                        )
                                        LedgerRegisterTab.GROUPS -> ExportManager.generateGenericExcelXml(
                                            sheetTitle = "Group Transactions",
                                            kpis = listOf("Entries" to filteredGroupExpenses.size.toString()),
                                            headers = listOf("Date", "Group", "Title", "Paid By", "Split", "Amount"),
                                            rows = filteredGroupExpenses.map { (gName, item) ->
                                                listOf(
                                                    DateUtils.formatDate(item.expense.dateMillis, datePattern),
                                                    gName,
                                                    item.expense.title,
                                                    item.paidByName,
                                                    item.expense.splitMethod,
                                                    item.expense.amount.toString()
                                                )
                                            },
                                            datePattern = datePattern
                                        )
                                        else -> ExportManager.generateExcelSpreadsheetXml(
                                            activeTab.label,
                                            filteredTransactions,
                                            state.categoryMap,
                                            state.accountMap,
                                            currency,
                                            datePattern
                                        )
                                    }
                                    val file = ExportManager.writeTextExportFile(context, "HisabKhataAI_Ledger_${System.currentTimeMillis()}.xls", xml)
                                    ExportManager.shareFile(context, file, "application/vnd.ms-excel", "Export Ledger Excel")
                                    onShowMessage("Ledger Excel exported")
                                }
                            )
                            if (activeTab != LedgerRegisterTab.UDHAR && activeTab != LedgerRegisterTab.GROUPS) {
                                DropdownMenuItem(
                                    text = { Text("Export CSV") },
                                    onClick = {
                                        showExportMenu = false
                                        val csv = ExportManager.generateCsvContent(filteredTransactions, state.categoryMap, state.accountMap, datePattern)
                                        val file = ExportManager.writeTextExportFile(context, "HisabKhataAI_Ledger_${System.currentTimeMillis()}.csv", csv)
                                        ExportManager.shareFile(context, file, "text/csv", "Export CSV")
                                        onShowMessage("CSV exported")
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        // 6 Register Filter Tabs (All | Expense | Income | Udhar | Groups | Recurring)
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(LedgerRegisterTab.entries) { tab ->
                    FilterChip(
                        selected = activeTab == tab,
                        onClick = {
                            onUpdateFilter { it.copy(typeFilter = if (tab == LedgerRegisterTab.ALL) null else tab.id) }
                        },
                        label = { Text(tab.label) },
                        modifier = Modifier.testTag("ledger_tab_${tab.id.lowercase()}")
                    )
                }
            }
        }

        // Search Bar + Advanced Filter Toggle
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = filter.searchQuery,
                    onValueChange = { q -> onUpdateFilter { it.copy(searchQuery = q) } },
                    placeholder = { Text("Search name, amount, contact, group...") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("ledger_search_input")
                )
                if (activeTab != LedgerRegisterTab.UDHAR && activeTab != LedgerRegisterTab.GROUPS) {
                    Surface(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { showAdvancedFilters = !showAdvancedFilters }
                            .testTag("ledger_filter_toggle"),
                        shape = RoundedCornerShape(16.dp),
                        color = if (showAdvancedFilters) MaterialTheme.colorScheme.primary else tokens.card
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.FilterList,
                                contentDescription = "Advanced filters",
                                tint = if (showAdvancedFilters) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }

        // Date Chips
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(
                    listOf(
                        DateFilterRange.TODAY,
                        DateFilterRange.THIS_WEEK,
                        DateFilterRange.THIS_MONTH,
                        DateFilterRange.LAST_MONTH,
                        DateFilterRange.THIS_YEAR,
                        DateFilterRange.ALL_TIME,
                        DateFilterRange.CUSTOM
                    )
                ) { range ->
                    FilterChip(
                        selected = filter.dateRange == range,
                        onClick = {
                            if (range == DateFilterRange.CUSTOM) showCustomDateDialog = true
                            else onUpdateFilter { it.copy(dateRange = range) }
                        },
                        label = { Text(range.label) }
                    )
                }
            }
        }

        // Advanced Filters for Standard Registers
        if (showAdvancedFilters && activeTab != LedgerRegisterTab.UDHAR && activeTab != LedgerRegisterTab.GROUPS) {
            item {
                RupeeFlowCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 18.dp, contentPadding = 14.dp) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Advanced Filters", style = MaterialTheme.typography.titleSmall)
                            TextButton(onClick = {
                                onUpdateFilter { LedgerFilterState(dateRange = DateFilterRange.THIS_MONTH, typeFilter = it.typeFilter) }
                            }) { Text("Reset") }
                        }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            item {
                                FilterChip(selected = filter.accountId == null, onClick = { onUpdateFilter { it.copy(accountId = null) } }, label = { Text("All Accounts") })
                            }
                            items(state.accounts) { acc ->
                                FilterChip(selected = filter.accountId == acc.account.id, onClick = { onUpdateFilter { it.copy(accountId = acc.account.id) } }, label = { Text(acc.account.name) })
                            }
                        }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            item {
                                FilterChip(selected = filter.categoryId == null, onClick = { onUpdateFilter { it.copy(categoryId = null) } }, label = { Text("All Categories") })
                            }
                            items(state.categories) { cat ->
                                FilterChip(selected = filter.categoryId == cat.id, onClick = { onUpdateFilter { it.copy(categoryId = cat.id) } }, label = { Text(cat.name) })
                            }
                        }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            item {
                                FilterChip(selected = filter.paymentMethod == null, onClick = { onUpdateFilter { it.copy(paymentMethod = null) } }, label = { Text("All Modes") })
                            }
                            items(PaymentMethod.standardOptions) { pm ->
                                FilterChip(selected = filter.paymentMethod == pm.name, onClick = { onUpdateFilter { it.copy(paymentMethod = pm.name) } }, label = { Text(pm.shortLabel) })
                            }
                        }
                    }
                }
            }
        }

        // Dynamic Body per Register
        when (activeTab) {
            LedgerRegisterTab.UDHAR -> {
                if (filteredUdhar.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Filled.People,
                            title = "No Udhar entries in this period",
                            subtitle = "Record lent money, borrowed money, or repayments from Len-Den or the (+) menu."
                        )
                    }
                } else {
                    items(filteredUdhar, key = { "udhar_${it.id}" }) { tx ->
                        val ut = UdharTransactionType.entries.firstOrNull { it.name == tx.type } ?: UdharTransactionType.LENT
                        val cName = contactNameMap[tx.contactId] ?: "Contact"
                        RupeeFlowCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 16.dp, contentPadding = 12.dp) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("$cName • ${ut.label}", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                    Text(
                                        "${DateUtils.formatDate(tx.dateMillis, datePattern)} • ${tx.paymentMethod}" + if (tx.notes.isNotBlank()) " • ${tx.notes}" else "",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        CurrencyFormatter.format(tx.amount, currency),
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = if (ut == UdharTransactionType.LENT || ut == UdharTransactionType.PAYMENT_RECEIVED) tokens.positive else tokens.negative
                                    )
                                    IconButton(onClick = { onDeleteUdharTransaction(tx.id) }, modifier = Modifier.size(32.dp)) {
                                        Icon(Icons.Filled.Delete, contentDescription = "Delete Udhar entry", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            LedgerRegisterTab.GROUPS -> {
                if (filteredGroupExpenses.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Filled.Groups,
                            title = "No group transactions in this period",
                            subtitle = "Add shared expenses inside any group to see them listed here."
                        )
                    }
                } else {
                    items(filteredGroupExpenses, key = { "grp_${it.second.expense.id}" }) { (groupName, item) ->
                        val exp = item.expense
                        RupeeFlowCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 16.dp, contentPadding = 12.dp) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${exp.title} ($groupName)", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                    Text(
                                        "Paid by ${item.paidByName} • ${DateUtils.formatDate(exp.dateMillis, datePattern)} • ${exp.splitMethod}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        CurrencyFormatter.format(exp.amount, currency),
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                    )
                                    IconButton(onClick = { onDeleteGroupExpense(exp.id) }, modifier = Modifier.size(32.dp)) {
                                        Icon(Icons.Filled.Delete, contentDescription = "Delete group expense", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            else -> {
                // Summary Strip
                item {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        RupeeFlowCard(modifier = Modifier.weight(1f), cornerRadius = 16.dp, contentPadding = 12.dp) {
                            Text("Filtered Income", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                CurrencyFormatter.format(filteredIncome, currency),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = tokens.positive,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        RupeeFlowCard(modifier = Modifier.weight(1f), cornerRadius = 16.dp, contentPadding = 12.dp) {
                            Text("Filtered Expense", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                CurrencyFormatter.format(filteredExpense, currency),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = tokens.negative,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                if (pagedItems.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = if (activeTab == LedgerRegisterTab.RECURRING) Icons.Filled.Repeat else Icons.Filled.ReceiptLong,
                            title = "No matching transactions",
                            subtitle = "Adjust your date filter or record a new transaction.",
                            actionLabel = "Add Expense",
                            onAction = { onAddTransaction(if (activeTab == LedgerRegisterTab.INCOME) TransactionType.INCOME.name else TransactionType.EXPENSE.name) }
                        )
                    }
                } else {
                    items(pagedItems, key = { it.id }) { tx ->
                        LedgerRegisterItemCard(
                            tx = tx,
                            categoryName = tx.categoryId?.let { state.categoryMap[it]?.name } ?: "Other",
                            iconName = tx.categoryId?.let { state.categoryMap[it]?.iconName } ?: "Category",
                            accountName = state.accountMap[tx.accountId]?.name ?: "Account",
                            runningBalance = runningBalanceByTxId[tx.id],
                            currency = currency,
                            datePattern = datePattern,
                            onEdit = { onEditTransaction(tx) },
                            onDuplicate = { onDuplicateTransaction(tx) },
                            onDelete = { deletingTx = tx }
                        )
                    }

                    if (totalPages > 1) {
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedButton(onClick = { currentPage = (safePage - 1).coerceAtLeast(0) }, enabled = safePage > 0) {
                                    Text("Previous")
                                }
                                Text("Page ${safePage + 1} of $totalPages", style = MaterialTheme.typography.labelLarge)
                                OutlinedButton(onClick = { currentPage = (safePage + 1).coerceAtMost(totalPages - 1) }, enabled = safePage < totalPages - 1) {
                                    Text("Next")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    deletingTx?.let { tx ->
        ConfirmDeleteDialog(
            title = "Delete Transaction?",
            message = "Delete \"${tx.title}\" (${CurrencyFormatter.format(tx.amount, currency)})? All totals will recalculate immediately.",
            onConfirm = {
                onDeleteTransaction(tx.id)
                deletingTx = null
            },
            onDismiss = { deletingTx = null }
        )
    }

    if (showCustomDateDialog) {
        CustomDateRangeDialog(
            initialStart = filter.customStartMillis ?: DateUtils.startOfDay(System.currentTimeMillis()),
            initialEnd = filter.customEndMillis ?: DateUtils.endOfDay(System.currentTimeMillis()),
            datePattern = datePattern,
            onApply = { s, e ->
                onUpdateFilter { it.copy(dateRange = DateFilterRange.CUSTOM, customStartMillis = s, customEndMillis = e) }
                showCustomDateDialog = false
            },
            onDismiss = { showCustomDateDialog = false }
        )
    }
}

@Composable
private fun LedgerRegisterItemCard(
    tx: TransactionEntity,
    categoryName: String,
    iconName: String,
    accountName: String,
    runningBalance: Double?,
    currency: com.example.data.model.CurrencyOption,
    datePattern: String,
    onEdit: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit
) {
    val tokens = RupeeFlowThemeTokens.colors
    val isIncome = tx.type == TransactionType.INCOME.name
    val amtColor = if (isIncome) tokens.positive else tokens.negative
    val prefix = if (isIncome) "+" else "-"

    RupeeFlowCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onEdit() }
            .testTag("ledger_item_${tx.id}"),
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
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = tx.title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (tx.receiptUri.isNotBlank()) {
                        Icon(Icons.Filled.AttachFile, contentDescription = "Has attachment", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(14.dp))
                    }
                }
                Text(
                    text = "#TX-${tx.id} • ${DateUtils.formatDate(tx.dateMillis, datePattern)} • $categoryName",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "$accountName • ${tx.paymentMethod}" + if (tx.notes.isNotBlank()) " • ${tx.notes}" else "",
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.mutedText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(8.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = prefix + CurrencyFormatter.format(tx.amount, currency),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = amtColor
                )
                if (runningBalance != null) {
                    Text(
                        text = "Bal ${CurrencyFormatter.formatCompact(runningBalance, currency)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row {
                    IconButton(onClick = onDuplicate, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Filled.ContentCopy, contentDescription = "Duplicate", modifier = Modifier.size(16.dp))
                    }
                    IconButton(onClick = onEdit, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Filled.Edit, contentDescription = "Edit", modifier = Modifier.size(16.dp))
                    }
                    IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Filled.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
    }
}
