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
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Sort
import androidx.compose.material.icons.filled.SwapHoriz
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
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.RupeeFlowCard
import com.example.ui.components.RupeeFlowSegmentedTabs
import com.example.ui.components.SegmentTabItem
import com.example.ui.components.categoryIconFor
import com.example.ui.theme.RupeeFlowThemeTokens
import com.example.util.CurrencyFormatter
import com.example.util.DateUtils
import com.example.util.ExportManager
import com.example.viewmodel.LedgerFilterState
import com.example.viewmodel.RupeeFlowUiState

private const val PAGE_SIZE = 15

@Composable
fun TransactionsScreen(
    state: RupeeFlowUiState,
    filteredTransactions: List<TransactionEntity>,
    onUpdateFilter: ((LedgerFilterState) -> LedgerFilterState) -> Unit,
    onAddTransaction: (String) -> Unit,
    onEditTransaction: (TransactionEntity) -> Unit,
    onDuplicateTransaction: (TransactionEntity) -> Unit,
    onDeleteTransaction: (Long) -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val tokens = RupeeFlowThemeTokens.colors
    val currency = state.settings.currency
    val filter = state.ledgerFilter

    var currentPage by remember(filteredTransactions.size, filter) { mutableIntStateOf(0) }
    var showSortMenu by remember { mutableStateOf(false) }
    var showExportMenu by remember { mutableStateOf(false) }
    var showAdvancedFilters by remember { mutableStateOf(false) }
    var showCustomDateDialog by remember { mutableStateOf(false) }
    var deletingTx by remember { mutableStateOf<TransactionEntity?>(null) }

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

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(tokens.canvas),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header + Export + Sort
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Transaction Register",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "${filteredTransactions.size} matching entries",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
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
                                Icon(Icons.Filled.Sort, contentDescription = "Sort transactions", modifier = Modifier.size(20.dp))
                            }
                        }
                        DropdownMenu(expanded = showSortMenu, onDismissRequest = { showSortMenu = false }) {
                            SortOption.entries.forEach { opt ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = opt.label,
                                            fontWeight = if (filter.sortOption == opt) FontWeight.Bold else FontWeight.Normal
                                        )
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
                                Icon(
                                    Icons.Filled.Download,
                                    contentDescription = "Export filtered records",
                                    tint = tokens.positive,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        DropdownMenu(expanded = showExportMenu, onDismissRequest = { showExportMenu = false }) {
                            DropdownMenuItem(
                                text = { Text("Export Filtered CSV") },
                                onClick = {
                                    showExportMenu = false
                                    val csv = ExportManager.generateCsvContent(
                                        filteredTransactions,
                                        state.categoryMap,
                                        state.accountMap,
                                        state.settings.dateFormat.pattern
                                    )
                                    val file = ExportManager.writeTextExportFile(
                                        context,
                                        "HisabKhataAI_Ledger_${System.currentTimeMillis()}.csv",
                                        csv
                                    )
                                    ExportManager.shareFile(context, file, "text/csv", "Export CSV")
                                    onShowMessage("CSV exported (${filteredTransactions.size} rows)")
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Export Filtered Excel (.xls)") },
                                onClick = {
                                    showExportMenu = false
                                    val xml = ExportManager.generateExcelSpreadsheetXml(
                                        "Transaction Register",
                                        filteredTransactions,
                                        state.categoryMap,
                                        state.accountMap,
                                        currency,
                                        state.settings.dateFormat.pattern
                                    )
                                    val file = ExportManager.writeTextExportFile(
                                        context,
                                        "HisabKhataAI_Ledger_${System.currentTimeMillis()}.xls",
                                        xml
                                    )
                                    ExportManager.shareFile(context, file, "application/vnd.ms-excel", "Export Excel")
                                    onShowMessage("Excel workbook exported")
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Export Filtered PDF") },
                                onClick = {
                                    showExportMenu = false
                                    val pdf = ExportManager.generatePdfReportFile(
                                        context,
                                        "Transaction Register",
                                        filter.dateRange.label,
                                        filteredTransactions,
                                        state.categoryMap,
                                        state.accountMap,
                                        currency,
                                        state.settings.dateFormat.pattern
                                    )
                                    ExportManager.shareFile(context, pdf, "application/pdf", "Export PDF")
                                    onShowMessage("Print-friendly PDF exported")
                                }
                            )
                        }
                    }
                }
            }
        }

        // Type Segmented Tabs (All | Expenses | Income | Transfers)
        item {
            RupeeFlowSegmentedTabs(
                items = listOf(
                    SegmentTabItem("ALL", "All"),
                    SegmentTabItem(TransactionType.EXPENSE.name, "Expense"),
                    SegmentTabItem(TransactionType.INCOME.name, "Income"),
                    SegmentTabItem(TransactionType.TRANSFER.name, "Transfer")
                ),
                selectedId = filter.typeFilter ?: "ALL",
                onSelect = { id ->
                    onUpdateFilter { it.copy(typeFilter = if (id == "ALL") null else id) }
                }
            )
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
                    placeholder = { Text("Search name, amount, category, date...") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("ledger_search_input")
                )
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

        // Date View Chips (Daily / Weekly / Monthly / Last Month / Year / All Time / Custom)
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
                            if (range == DateFilterRange.CUSTOM) {
                                showCustomDateDialog = true
                            } else {
                                onUpdateFilter { it.copy(dateRange = range) }
                            }
                        },
                        label = { Text(range.label) }
                    )
                }
            }
        }

        // Collapsible Advanced Filters (Category, Account, Payment Method)
        if (showAdvancedFilters) {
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
                                onUpdateFilter { LedgerFilterState(dateRange = DateFilterRange.THIS_MONTH) }
                            }) { Text("Reset Filters") }
                        }

                        Text("Account", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            item {
                                FilterChip(
                                    selected = filter.accountId == null,
                                    onClick = { onUpdateFilter { it.copy(accountId = null) } },
                                    label = { Text("All Accounts") }
                                )
                            }
                            items(state.accounts) { acc ->
                                FilterChip(
                                    selected = filter.accountId == acc.account.id,
                                    onClick = { onUpdateFilter { it.copy(accountId = acc.account.id) } },
                                    label = { Text(acc.account.name) }
                                )
                            }
                        }

                        Text("Category", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            item {
                                FilterChip(
                                    selected = filter.categoryId == null,
                                    onClick = { onUpdateFilter { it.copy(categoryId = null) } },
                                    label = { Text("All Categories") }
                                )
                            }
                            items(state.categories) { cat ->
                                FilterChip(
                                    selected = filter.categoryId == cat.id,
                                    onClick = { onUpdateFilter { it.copy(categoryId = cat.id) } },
                                    label = { Text(cat.name) }
                                )
                            }
                        }

                        Text("Payment Method", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            item {
                                FilterChip(
                                    selected = filter.paymentMethod == null,
                                    onClick = { onUpdateFilter { it.copy(paymentMethod = null) } },
                                    label = { Text("All Modes") }
                                )
                            }
                            items(PaymentMethod.entries) { pm ->
                                FilterChip(
                                    selected = filter.paymentMethod == pm.name,
                                    onClick = { onUpdateFilter { it.copy(paymentMethod = pm.name) } },
                                    label = { Text(pm.shortLabel) }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Filtered Summary Strip
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                RupeeFlowCard(
                    modifier = Modifier.weight(1f),
                    cornerRadius = 16.dp,
                    contentPadding = 12.dp
                ) {
                    Text("Filtered Income", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        text = CurrencyFormatter.format(filteredIncome, currency),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = tokens.positive,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                RupeeFlowCard(
                    modifier = Modifier.weight(1f),
                    cornerRadius = 16.dp,
                    contentPadding = 12.dp
                ) {
                    Text("Filtered Expense", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        text = CurrencyFormatter.format(filteredExpense, currency),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = tokens.negative,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Transaction List or Empty State
        if (pagedItems.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Filled.ReceiptLong,
                    title = "No matching transactions",
                    subtitle = "Try adjusting your filters or record a new transaction to populate your register.",
                    actionLabel = "Add Transaction",
                    onAction = { onAddTransaction(filter.typeFilter ?: TransactionType.EXPENSE.name) }
                )
            }
        } else {
            items(pagedItems, key = { it.id }) { tx ->
                LedgerRegisterItemCard(
                    tx = tx,
                    categoryName = tx.categoryId?.let { state.categoryMap[it]?.name }
                        ?: if (tx.type == TransactionType.TRANSFER.name) "Account Transfer" else "Other",
                    iconName = tx.categoryId?.let { state.categoryMap[it]?.iconName } ?: "Category",
                    accountName = state.accountMap[tx.accountId]?.name ?: "Account",
                    toAccountName = tx.toAccountId?.let { state.accountMap[it]?.name },
                    currency = state.settings.currency,
                    datePattern = state.settings.dateFormat.pattern,
                    onEdit = { onEditTransaction(tx) },
                    onDuplicate = { onDuplicateTransaction(tx) },
                    onDelete = { deletingTx = tx }
                )
            }

            // Pagination Bar
            if (totalPages > 1) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = { currentPage = (safePage - 1).coerceAtLeast(0) },
                            enabled = safePage > 0
                        ) { Text("Previous") }
                        Text(
                            text = "Page ${safePage + 1} of $totalPages",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedButton(
                            onClick = { currentPage = (safePage + 1).coerceAtMost(totalPages - 1) },
                            enabled = safePage < totalPages - 1
                        ) { Text("Next") }
                    }
                }
            }
        }
    }

    deletingTx?.let { tx ->
        ConfirmDeleteDialog(
            title = "Delete Transaction?",
            message = "Delete \"${tx.title}\" (${CurrencyFormatter.format(tx.amount, currency)})? Account balances and budgets will recalculate automatically.",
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
            datePattern = state.settings.dateFormat.pattern,
            onApply = { s, e ->
                onUpdateFilter {
                    it.copy(dateRange = DateFilterRange.CUSTOM, customStartMillis = s, customEndMillis = e)
                }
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
    toAccountName: String?,
    currency: com.example.data.model.CurrencyOption,
    datePattern: String,
    onEdit: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit
) {
    val tokens = RupeeFlowThemeTokens.colors
    val isIncome = tx.type == TransactionType.INCOME.name
    val isTransfer = tx.type == TransactionType.TRANSFER.name
    val amtColor = when {
        isIncome -> tokens.positive
        isTransfer -> tokens.transfer
        else -> tokens.negative
    }
    val prefix = when {
        isIncome -> "+"
        isTransfer -> "⇄ "
        else -> "-"
    }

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
                    .background(if (isIncome) tokens.mintSoftSurface else if (isTransfer) tokens.transferSoft else tokens.pill),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isTransfer) Icons.Filled.SwapHoriz else categoryIconFor(iconName),
                    contentDescription = categoryName,
                    tint = if (isIncome) tokens.positive else if (isTransfer) tokens.transfer else MaterialTheme.colorScheme.primary,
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
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (tx.receiptUri.isNotBlank()) {
                        Icon(
                            imageVector = Icons.Filled.AttachFile,
                            contentDescription = "Has receipt attachment",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
                Text(
                    text = "#${tx.id} • ${DateUtils.formatDate(tx.dateMillis, datePattern)} • $categoryName" +
                        if (tx.subcategory.isNotBlank()) " / ${tx.subcategory}" else "",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (isTransfer && toAccountName != null) {
                        "$accountName → $toAccountName • ${tx.paymentMethod}"
                    } else {
                        "$accountName • ${tx.paymentMethod}" + if (tx.notes.isNotBlank()) " • ${tx.notes}" else ""
                    },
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
                Row {
                    IconButton(onClick = onDuplicate, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Filled.ContentCopy, contentDescription = "Duplicate", modifier = Modifier.size(16.dp))
                    }
                    IconButton(onClick = onEdit, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Filled.Edit, contentDescription = "Edit", modifier = Modifier.size(16.dp))
                    }
                    IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
                        Icon(
                            Icons.Filled.Delete,
                            contentDescription = "Delete",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}
