package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Sort
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.TransactionEntity
import com.example.data.model.CurrencyOption
import com.example.data.model.DateFilterRange
import com.example.data.model.PaymentMethod
import com.example.data.model.SortOption
import com.example.data.model.TransactionType
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.RupeeFlowCard
import com.example.ui.components.categoryIconFor
import com.example.ui.theme.RupeeFlowThemeTokens
import com.example.util.CurrencyFormatter
import com.example.util.DateUtils
import com.example.viewmodel.RupeeFlowUiState
import java.util.Locale

@Composable
fun ExpenseTabScreen(
    state: RupeeFlowUiState,
    onAddExpense: () -> Unit,
    onEditExpense: (TransactionEntity) -> Unit,
    onDeleteExpense: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = RupeeFlowThemeTokens.colors
    val currency = state.settings.currency
    val datePattern = state.settings.dateFormat.pattern

    var searchQuery by remember { mutableStateOf("") }
    var dateRange by remember { mutableStateOf(DateFilterRange.THIS_MONTH) }
    var customStart by remember { mutableLongStateOf(DateUtils.getDateRangeBounds(DateFilterRange.THIS_MONTH).first) }
    var customEnd by remember { mutableLongStateOf(DateUtils.getDateRangeBounds(DateFilterRange.THIS_MONTH).second) }
    var showCustomDateDialog by remember { mutableStateOf(false) }
    var selectedCategoryId by remember { mutableStateOf<Long?>(null) }
    var minAmountText by remember { mutableStateOf("") }
    var maxAmountText by remember { mutableStateOf("") }
    var sortOption by remember { mutableStateOf(SortOption.DATE_DESC) }
    var showSortMenu by remember { mutableStateOf(false) }
    var showFilters by remember { mutableStateOf(false) }
    var deletingTx by remember { mutableStateOf<TransactionEntity?>(null) }

    val (rangeStart, rangeEnd) = remember(dateRange, state.selectedReferenceMonthMillis, customStart, customEnd, state.settings.financialYearStart) {
        DateUtils.getDateRangeBounds(
            filter = dateRange,
            referenceMillis = state.selectedReferenceMonthMillis,
            customStart = customStart,
            customEnd = customEnd,
            fyStart = state.settings.financialYearStart
        )
    }

    val filteredExpenses = remember(
        state.allTransactions,
        rangeStart,
        rangeEnd,
        selectedCategoryId,
        searchQuery,
        minAmountText,
        maxAmountText,
        sortOption,
        state.categoryMap,
        state.accountMap
    ) {
        val q = searchQuery.trim().lowercase(Locale.getDefault())
        val minAmt = minAmountText.toDoubleOrNull()
        val maxAmt = maxAmountText.toDoubleOrNull()

        val list = state.allTransactions.filter { tx ->
            if (tx.type != TransactionType.EXPENSE.name) return@filter false
            if (tx.dateMillis !in rangeStart..rangeEnd) return@filter false
            if (selectedCategoryId != null && tx.categoryId != selectedCategoryId) return@filter false
            if (minAmt != null && tx.amount < minAmt) return@filter false
            if (maxAmt != null && tx.amount > maxAmt) return@filter false
            if (q.isNotEmpty()) {
                val catName = tx.categoryId?.let { state.categoryMap[it]?.name } ?: ""
                val accName = state.accountMap[tx.accountId]?.name ?: ""
                val matched = tx.title.lowercase(Locale.getDefault()).contains(q) ||
                    catName.lowercase(Locale.getDefault()).contains(q) ||
                    accName.lowercase(Locale.getDefault()).contains(q) ||
                    tx.notes.lowercase(Locale.getDefault()).contains(q) ||
                    tx.amount.toLong().toString().contains(q)
                if (!matched) return@filter false
            }
            true
        }
        when (sortOption) {
            SortOption.DATE_DESC -> list.sortedWith(compareByDescending<TransactionEntity> { it.dateMillis }.thenByDescending { it.id })
            SortOption.DATE_ASC -> list.sortedWith(compareBy<TransactionEntity> { it.dateMillis }.thenBy { it.id })
            SortOption.AMOUNT_DESC -> list.sortedByDescending { it.amount }
            SortOption.AMOUNT_ASC -> list.sortedBy { it.amount }
        }
    }

    val filteredTotal = remember(filteredExpenses) { filteredExpenses.sumOf { it.amount } }
    val activeFilterCount = (if (selectedCategoryId != null) 1 else 0) +
        (if (minAmountText.isNotBlank() || maxAmountText.isNotBlank()) 1 else 0)

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(tokens.canvas),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header + Add Expense CTA
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Expenses",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "${filteredExpenses.size} entries • ${dateRange.label}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Button(
                    onClick = onAddExpense,
                    shape = CircleShape,
                    modifier = Modifier.testTag("expense_tab_add_button")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Add Expense")
                }
            }
        }

        // Expense Summary Hero Card
        item {
            RupeeFlowCard(modifier = Modifier.fillMaxWidth(), contentPadding = 16.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "FILTERED EXPENSES",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = CurrencyFormatter.format(filteredTotal, currency),
                            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = tokens.negative,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = tokens.pill
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalAlignment = Alignment.End
                        ) {
                            Text(
                                text = "Today",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = CurrencyFormatter.format(state.dashboard.todaysExpenses, currency, false),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }

        // Search + Filter + Sort Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search expenses, category, amount...") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("expense_search_input")
                )
                Surface(
                    modifier = Modifier
                        .size(50.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { showFilters = !showFilters }
                        .testTag("expense_filter_button"),
                    shape = RoundedCornerShape(16.dp),
                    color = if (showFilters || activeFilterCount > 0) MaterialTheme.colorScheme.primary else tokens.card
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.FilterList,
                            contentDescription = "Filter expenses",
                            tint = if (showFilters || activeFilterCount > 0) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
                Box {
                    Surface(
                        modifier = Modifier
                            .size(50.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { showSortMenu = true }
                            .testTag("expense_sort_button"),
                        shape = RoundedCornerShape(16.dp),
                        color = tokens.card
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Filled.Sort, contentDescription = "Sort expenses")
                        }
                    }
                    DropdownMenu(expanded = showSortMenu, onDismissRequest = { showSortMenu = false }) {
                        SortOption.entries.forEach { opt ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        opt.label,
                                        fontWeight = if (sortOption == opt) FontWeight.Bold else FontWeight.Normal
                                    )
                                },
                                onClick = {
                                    sortOption = opt
                                    showSortMenu = false
                                }
                            )
                        }
                    }
                }
            }
        }

        // Date Filter Chips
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
                        selected = dateRange == range,
                        onClick = {
                            if (range == DateFilterRange.CUSTOM) showCustomDateDialog = true
                            else dateRange = range
                        },
                        label = { Text(range.label) }
                    )
                }
            }
        }

        // Collapsible Category + Amount Range Filters
        item {
            AnimatedVisibility(visible = showFilters) {
                RupeeFlowCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 18.dp, contentPadding = 14.dp) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Filter by Category & Amount", style = MaterialTheme.typography.titleSmall)
                            TextButton(onClick = {
                                selectedCategoryId = null
                                minAmountText = ""
                                maxAmountText = ""
                            }) { Text("Reset") }
                        }

                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            item {
                                FilterChip(
                                    selected = selectedCategoryId == null,
                                    onClick = { selectedCategoryId = null },
                                    label = { Text("All Categories") }
                                )
                            }
                            items(state.expenseCategories) { cat ->
                                FilterChip(
                                    selected = selectedCategoryId == cat.id,
                                    onClick = { selectedCategoryId = cat.id },
                                    label = { Text(cat.name) }
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = minAmountText,
                                onValueChange = { minAmountText = it.filter { c -> c.isDigit() || c == '.' } },
                                label = { Text("Min (${currency.symbol})") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = maxAmountText,
                                onValueChange = { maxAmountText = it.filter { c -> c.isDigit() || c == '.' } },
                                label = { Text("Max (${currency.symbol})") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        // Expense Items
        if (filteredExpenses.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Filled.ArrowUpward,
                    title = "No expenses found",
                    subtitle = "Tap Add Expense to quickly record spending with smart category detection.",
                    actionLabel = "Add Expense",
                    onAction = onAddExpense
                )
            }
        } else {
            items(filteredExpenses, key = { it.id }) { tx ->
                DetailedTransactionItemCard(
                    tx = tx,
                    categoryName = tx.categoryId?.let { state.categoryMap[it]?.name } ?: "Other",
                    iconName = tx.categoryId?.let { state.categoryMap[it]?.iconName } ?: "Category",
                    accountName = state.accountMap[tx.accountId]?.name ?: "Account",
                    currency = currency,
                    datePattern = datePattern,
                    onEdit = { onEditExpense(tx) },
                    onDelete = { deletingTx = tx }
                )
            }
        }
    }

    deletingTx?.let { tx ->
        ConfirmDeleteDialog(
            title = "Delete Expense?",
            message = "Delete \"${tx.title}\" (${CurrencyFormatter.format(tx.amount, currency)})? Balances and budgets will recalculate immediately.",
            onConfirm = {
                onDeleteExpense(tx.id)
                deletingTx = null
            },
            onDismiss = { deletingTx = null }
        )
    }

    if (showCustomDateDialog) {
        CustomDateRangeDialog(
            initialStart = customStart,
            initialEnd = customEnd,
            datePattern = datePattern,
            onApply = { s, e ->
                customStart = s
                customEnd = e
                dateRange = DateFilterRange.CUSTOM
                showCustomDateDialog = false
            },
            onDismiss = { showCustomDateDialog = false }
        )
    }
}

@Composable
fun IncomeTabScreen(
    state: RupeeFlowUiState,
    onAddIncome: () -> Unit,
    onEditIncome: (TransactionEntity) -> Unit,
    onDeleteIncome: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = RupeeFlowThemeTokens.colors
    val currency = state.settings.currency
    val datePattern = state.settings.dateFormat.pattern

    var searchQuery by remember { mutableStateOf("") }
    var dateRange by remember { mutableStateOf(DateFilterRange.THIS_MONTH) }
    var customStart by remember { mutableLongStateOf(DateUtils.getDateRangeBounds(DateFilterRange.THIS_MONTH).first) }
    var customEnd by remember { mutableLongStateOf(DateUtils.getDateRangeBounds(DateFilterRange.THIS_MONTH).second) }
    var showCustomDateDialog by remember { mutableStateOf(false) }
    var selectedCategoryId by remember { mutableStateOf<Long?>(null) }
    var selectedAccountId by remember { mutableStateOf<Long?>(null) }
    var sortOption by remember { mutableStateOf(SortOption.DATE_DESC) }
    var showSortMenu by remember { mutableStateOf(false) }
    var showFilters by remember { mutableStateOf(false) }
    var deletingTx by remember { mutableStateOf<TransactionEntity?>(null) }

    val (rangeStart, rangeEnd) = remember(dateRange, state.selectedReferenceMonthMillis, customStart, customEnd, state.settings.financialYearStart) {
        DateUtils.getDateRangeBounds(
            filter = dateRange,
            referenceMillis = state.selectedReferenceMonthMillis,
            customStart = customStart,
            customEnd = customEnd,
            fyStart = state.settings.financialYearStart
        )
    }

    val filteredIncome = remember(
        state.allTransactions,
        rangeStart,
        rangeEnd,
        selectedCategoryId,
        selectedAccountId,
        searchQuery,
        sortOption,
        state.categoryMap,
        state.accountMap
    ) {
        val q = searchQuery.trim().lowercase(Locale.getDefault())
        val list = state.allTransactions.filter { tx ->
            if (tx.type != TransactionType.INCOME.name) return@filter false
            if (tx.dateMillis !in rangeStart..rangeEnd) return@filter false
            if (selectedCategoryId != null && tx.categoryId != selectedCategoryId) return@filter false
            if (selectedAccountId != null && tx.accountId != selectedAccountId) return@filter false
            if (q.isNotEmpty()) {
                val catName = tx.categoryId?.let { state.categoryMap[it]?.name } ?: ""
                val accName = state.accountMap[tx.accountId]?.name ?: ""
                val matched = tx.title.lowercase(Locale.getDefault()).contains(q) ||
                    tx.source.lowercase(Locale.getDefault()).contains(q) ||
                    catName.lowercase(Locale.getDefault()).contains(q) ||
                    accName.lowercase(Locale.getDefault()).contains(q) ||
                    tx.notes.lowercase(Locale.getDefault()).contains(q) ||
                    tx.amount.toLong().toString().contains(q)
                if (!matched) return@filter false
            }
            true
        }
        when (sortOption) {
            SortOption.DATE_DESC -> list.sortedWith(compareByDescending<TransactionEntity> { it.dateMillis }.thenByDescending { it.id })
            SortOption.DATE_ASC -> list.sortedWith(compareBy<TransactionEntity> { it.dateMillis }.thenBy { it.id })
            SortOption.AMOUNT_DESC -> list.sortedByDescending { it.amount }
            SortOption.AMOUNT_ASC -> list.sortedBy { it.amount }
        }
    }

    val filteredTotal = remember(filteredIncome) { filteredIncome.sumOf { it.amount } }
    val activeFilterCount = (if (selectedCategoryId != null) 1 else 0) + (if (selectedAccountId != null) 1 else 0)

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(tokens.canvas),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Income",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "${filteredIncome.size} entries • ${dateRange.label}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Button(
                    onClick = onAddIncome,
                    shape = CircleShape,
                    modifier = Modifier.testTag("income_tab_add_button")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Add Income")
                }
            }
        }

        // Emerald Aura Income Summary Card
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = tokens.card,
                border = BorderStroke(1.dp, tokens.border.copy(alpha = 0.55f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.horizontalGradient(
                                listOf(tokens.mintHeroAura.copy(alpha = if (tokens.isDark) 0.4f else 0.7f), tokens.card)
                            )
                        )
                        .padding(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "FILTERED INCOME",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = CurrencyFormatter.format(filteredTotal, currency),
                                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = tokens.positive,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = tokens.mintChipBg
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalAlignment = Alignment.End
                            ) {
                                Text(
                                    text = "Today",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = tokens.positive
                                )
                                Text(
                                    text = CurrencyFormatter.format(state.dashboard.todaysIncome, currency, false),
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = tokens.positive
                                )
                            }
                        }
                    }
                }
            }
        }

        // Search + Filter + Sort
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search source, payer, income title...") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("income_search_input")
                )
                Surface(
                    modifier = Modifier
                        .size(50.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { showFilters = !showFilters }
                        .testTag("income_filter_button"),
                    shape = RoundedCornerShape(16.dp),
                    color = if (showFilters || activeFilterCount > 0) MaterialTheme.colorScheme.primary else tokens.card
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.FilterList,
                            contentDescription = "Filter income",
                            tint = if (showFilters || activeFilterCount > 0) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
                Box {
                    Surface(
                        modifier = Modifier
                            .size(50.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { showSortMenu = true }
                            .testTag("income_sort_button"),
                        shape = RoundedCornerShape(16.dp),
                        color = tokens.card
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Filled.Sort, contentDescription = "Sort income")
                        }
                    }
                    DropdownMenu(expanded = showSortMenu, onDismissRequest = { showSortMenu = false }) {
                        SortOption.entries.forEach { opt ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        opt.label,
                                        fontWeight = if (sortOption == opt) FontWeight.Bold else FontWeight.Normal
                                    )
                                },
                                onClick = {
                                    sortOption = opt
                                    showSortMenu = false
                                }
                            )
                        }
                    }
                }
            }
        }

        // Date Filter Chips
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
                        selected = dateRange == range,
                        onClick = {
                            if (range == DateFilterRange.CUSTOM) showCustomDateDialog = true
                            else dateRange = range
                        },
                        label = { Text(range.label) }
                    )
                }
            }
        }

        // Collapsible Category + Account Filter
        item {
            AnimatedVisibility(visible = showFilters) {
                RupeeFlowCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 18.dp, contentPadding = 14.dp) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Filter by Source Category & Account", style = MaterialTheme.typography.titleSmall)
                            TextButton(onClick = {
                                selectedCategoryId = null
                                selectedAccountId = null
                            }) { Text("Reset") }
                        }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            item {
                                FilterChip(
                                    selected = selectedCategoryId == null,
                                    onClick = { selectedCategoryId = null },
                                    label = { Text("All Categories") }
                                )
                            }
                            items(state.incomeCategories) { cat ->
                                FilterChip(
                                    selected = selectedCategoryId == cat.id,
                                    onClick = { selectedCategoryId = cat.id },
                                    label = { Text(cat.name) }
                                )
                            }
                        }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            item {
                                FilterChip(
                                    selected = selectedAccountId == null,
                                    onClick = { selectedAccountId = null },
                                    label = { Text("All Accounts") }
                                )
                            }
                            items(state.accounts) { acc ->
                                FilterChip(
                                    selected = selectedAccountId == acc.account.id,
                                    onClick = { selectedAccountId = acc.account.id },
                                    label = { Text(acc.account.name) }
                                )
                            }
                        }
                    }
                }
            }
        }

        if (filteredIncome.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Filled.ArrowDownward,
                    title = "No income recorded yet",
                    subtitle = "Add salary, business revenue, freelance earnings, or other income with source and payment account details.",
                    actionLabel = "Add Income",
                    onAction = onAddIncome
                )
            }
        } else {
            items(filteredIncome, key = { it.id }) { tx ->
                DetailedTransactionItemCard(
                    tx = tx,
                    categoryName = tx.categoryId?.let { state.categoryMap[it]?.name } ?: "Income",
                    iconName = tx.categoryId?.let { state.categoryMap[it]?.iconName } ?: "Payments",
                    accountName = state.accountMap[tx.accountId]?.name ?: "Account",
                    currency = currency,
                    datePattern = datePattern,
                    onEdit = { onEditIncome(tx) },
                    onDelete = { deletingTx = tx }
                )
            }
        }
    }

    deletingTx?.let { tx ->
        ConfirmDeleteDialog(
            title = "Delete Income Entry?",
            message = "Delete \"${tx.title}\" (${CurrencyFormatter.format(tx.amount, currency)})? Account balances and monthly savings will recalculate immediately.",
            onConfirm = {
                onDeleteIncome(tx.id)
                deletingTx = null
            },
            onDismiss = { deletingTx = null }
        )
    }

    if (showCustomDateDialog) {
        CustomDateRangeDialog(
            initialStart = customStart,
            initialEnd = customEnd,
            datePattern = datePattern,
            onApply = { s, e ->
                customStart = s
                customEnd = e
                dateRange = DateFilterRange.CUSTOM
                showCustomDateDialog = false
            },
            onDismiss = { showCustomDateDialog = false }
        )
    }
}

@Composable
internal fun DetailedTransactionItemCard(
    tx: TransactionEntity,
    categoryName: String,
    iconName: String,
    accountName: String,
    currency: CurrencyOption,
    datePattern: String,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val tokens = RupeeFlowThemeTokens.colors
    val isIncome = tx.type == TransactionType.INCOME.name
    val paymentLabel = PaymentMethod.entries.firstOrNull { it.name == tx.paymentMethod }?.shortLabel ?: tx.paymentMethod

    RupeeFlowCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onEdit() }
            .testTag("tx_detail_card_${tx.id}"),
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
                    .background(if (isIncome) tokens.mintSoftSurface else tokens.pill),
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
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        text = tx.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (tx.receiptUri.isNotBlank()) {
                        Icon(
                            imageVector = Icons.Filled.AttachFile,
                            contentDescription = "Has bill attachment",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
                val sourcePart = if (isIncome && tx.source.isNotBlank()) "${tx.source} • " else ""
                Text(
                    text = "$sourcePart$categoryName • $accountName ($paymentLabel)",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Date: ${DateUtils.formatDate(tx.dateMillis, datePattern)} • Added: ${DateUtils.formatDate(tx.createdAt, datePattern)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.mutedText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(8.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = (if (isIncome) "+" else "-") + CurrencyFormatter.format(tx.amount, currency),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = if (isIncome) tokens.positive else tokens.negative
                )
                Row {
                    IconButton(onClick = onEdit, modifier = Modifier.size(34.dp)) {
                        Icon(Icons.Filled.Edit, contentDescription = "Edit", modifier = Modifier.size(16.dp))
                    }
                    IconButton(onClick = onDelete, modifier = Modifier.size(34.dp)) {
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
