package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.ImportExport
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.TrackChanges
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.CategoryEntity
import com.example.data.model.TransactionType
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.RupeeFlowCard
import com.example.ui.components.categoryIconFor
import com.example.ui.theme.RupeeFlowThemeTokens
import com.example.util.ExportManager
import com.example.viewmodel.RupeeFlowUiState
import kotlinx.coroutines.launch

enum class MoreDestination {
    LEDGER,
    FRIENDS,
    GROUPS,
    REPEATS,
    CATEGORIES,
    PAYMENT_ACCOUNTS,
    BUDGET_SETTINGS,
    REPORTS,
    BACKUP_RESTORE,
    IMPORT_EXPORT,
    APP_SETTINGS,
    HELP_SUPPORT
}

@Composable
fun MoreScreen(
    state: RupeeFlowUiState,
    onNavigate: (MoreDestination) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = RupeeFlowThemeTokens.colors

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(tokens.canvas),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column {
                Text(
                    text = "More",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Ledger, Khata tools, planning, reports & backup",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Group 1: Registers, People & Groups
        item {
            MoreSectionCard(
                sectionTitle = "REGISTERS & KHATA",
                items = listOf(
                    MoreMenuItem(
                        destination = MoreDestination.LEDGER,
                        icon = Icons.Filled.ReceiptLong,
                        title = "Ledger",
                        subtitle = "${state.allTransactions.size} transactions • Expense, Income, Udhar & Group registers"
                    ),
                    MoreMenuItem(
                        destination = MoreDestination.FRIENDS,
                        icon = Icons.Filled.People,
                        title = "Friends / Contacts",
                        subtitle = "${state.udharContacts.size} contacts • Track money lent, borrowed & repayments"
                    ),
                    MoreMenuItem(
                        destination = MoreDestination.GROUPS,
                        icon = Icons.Filled.Groups,
                        title = "Groups",
                        subtitle = "${state.groups.size} groups • Split bills equally, custom or by percentage"
                    ),
                    MoreMenuItem(
                        destination = MoreDestination.REPEATS,
                        icon = Icons.Filled.Repeat,
                        title = "Repeats",
                        subtitle = "${state.recurringRules.count { it.rule.isActive }} active recurring bills & salary schedules"
                    )
                ),
                onNavigate = onNavigate
            )
        }

        // Group 2: Setup & Analytics
        item {
            MoreSectionCard(
                sectionTitle = "FINANCE TOOLS & ANALYTICS",
                items = listOf(
                    MoreMenuItem(
                        destination = MoreDestination.CATEGORIES,
                        icon = Icons.Filled.Category,
                        title = "Categories",
                        subtitle = "${state.categories.size} categories • Search, add, edit or remove"
                    ),
                    MoreMenuItem(
                        destination = MoreDestination.PAYMENT_ACCOUNTS,
                        icon = Icons.Filled.AccountBalanceWallet,
                        title = "Payment Accounts",
                        subtitle = "${state.accounts.size} accounts • Cash, Bank, UPI, Cards & Wallets"
                    ),
                    MoreMenuItem(
                        destination = MoreDestination.BUDGET_SETTINGS,
                        icon = Icons.Filled.TrackChanges,
                        title = "Budget Settings",
                        subtitle = "${state.budgets.size} budget limits • Monthly, weekly & category caps"
                    ),
                    MoreMenuItem(
                        destination = MoreDestination.REPORTS,
                        icon = Icons.Filled.BarChart,
                        title = "Reports",
                        subtitle = "11 financial, Udhar, group & budget reports with PDF/Excel"
                    )
                ),
                onNavigate = onNavigate
            )
        }

        // Group 3: Data, Settings & Support
        item {
            MoreSectionCard(
                sectionTitle = "DATA, SETTINGS & SUPPORT",
                items = listOf(
                    MoreMenuItem(
                        destination = MoreDestination.BACKUP_RESTORE,
                        icon = Icons.Filled.Backup,
                        title = "Backup & Restore",
                        subtitle = "Save or restore full local JSON backup anytime"
                    ),
                    MoreMenuItem(
                        destination = MoreDestination.IMPORT_EXPORT,
                        icon = Icons.Filled.ImportExport,
                        title = "Import / Export",
                        subtitle = "Export reports as PDF, Excel (.xls), CSV or JSON"
                    ),
                    MoreMenuItem(
                        destination = MoreDestination.APP_SETTINGS,
                        icon = Icons.Filled.Settings,
                        title = "App Settings",
                        subtitle = "Profile, dark mode, currency (₹), date format & reset"
                    ),
                    MoreMenuItem(
                        destination = MoreDestination.HELP_SUPPORT,
                        icon = Icons.AutoMirrored.Filled.HelpOutline,
                        title = "Help & Support",
                        subtitle = "Quick guides for Expense, Income, Udhar & Group splits"
                    )
                ),
                onNavigate = onNavigate
            )
        }

        item {
            Text(
                text = stringResource(R.string.developer_credit),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
            )
        }
    }
}

private data class MoreMenuItem(
    val destination: MoreDestination,
    val icon: ImageVector,
    val title: String,
    val subtitle: String
)

@Composable
private fun MoreSectionCard(
    sectionTitle: String,
    items: List<MoreMenuItem>,
    onNavigate: (MoreDestination) -> Unit
) {
    val tokens = RupeeFlowThemeTokens.colors
    RupeeFlowCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 22.dp, contentPadding = 14.dp) {
        Text(
            text = sectionTitle,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
        )
        Spacer(Modifier.height(4.dp))
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items.forEachIndexed { idx, item ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onNavigate(item.destination) }
                        .padding(horizontal = 6.dp, vertical = 10.dp)
                        .testTag("more_item_${item.destination.name.lowercase()}"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(tokens.mintSoftSurface),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = item.icon,
                            contentDescription = item.title,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = item.title,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = item.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (idx < items.lastIndex) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 58.dp)
                            .height(1.dp)
                            .background(tokens.border.copy(alpha = 0.5f))
                    )
                }
            }
        }
    }
}

@Composable
fun CategoriesManagementScreen(
    state: RupeeFlowUiState,
    onBack: () -> Unit,
    onSaveCategory: (CategoryEntity) -> Unit,
    onDeleteCategory: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }
    val tokens = RupeeFlowThemeTokens.colors

    var activeType by remember { mutableStateOf(TransactionType.EXPENSE.name) }
    var searchQuery by remember { mutableStateOf("") }
    var editingCategory by remember { mutableStateOf<CategoryEntity?>(null) }
    var showDialog by remember { mutableStateOf(false) }
    var deletingCategory by remember { mutableStateOf<CategoryEntity?>(null) }

    val list = remember(state.categories, activeType, searchQuery) {
        val base = if (activeType == TransactionType.EXPENSE.name) state.expenseCategories else state.incomeCategories
        val q = searchQuery.trim()
        if (q.isEmpty()) base else base.filter {
            it.name.contains(q, ignoreCase = true) || it.subcategoriesCsv.contains(q, ignoreCase = true)
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(tokens.canvas),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 48.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .clickable { onBack() },
                        shape = CircleShape,
                        color = tokens.pill
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", modifier = Modifier.size(20.dp))
                        }
                    }
                    Column {
                        Text("Categories", style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold))
                        Text("Add, edit or delete custom categories", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Button(
                    onClick = {
                        editingCategory = null
                        showDialog = true
                    },
                    shape = CircleShape,
                    modifier = Modifier.testTag("manage_add_category_button")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Add")
                }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = activeType == TransactionType.EXPENSE.name,
                    onClick = { activeType = TransactionType.EXPENSE.name },
                    label = { Text("Expense (${state.expenseCategories.size})") }
                )
                FilterChip(
                    selected = activeType == TransactionType.INCOME.name,
                    onClick = { activeType = TransactionType.INCOME.name },
                    label = { Text("Income (${state.incomeCategories.size})") }
                )
            }
        }

        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search categories...") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )
        }

        items(list, key = { it.id }) { cat ->
            RupeeFlowCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 16.dp, contentPadding = 12.dp) {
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
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(tokens.mintSoftSurface),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(categoryIconFor(cat.iconName), contentDescription = cat.name, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(19.dp))
                        }
                        Column {
                            Text(cat.name, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                            if (cat.subcategoriesCsv.isNotBlank()) {
                                Text(
                                    text = cat.subcategoriesCsv,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                    Row {
                        IconButton(onClick = {
                            editingCategory = cat
                            showDialog = true
                        }) { Icon(Icons.Filled.Edit, contentDescription = "Edit category", modifier = Modifier.size(18.dp)) }
                        IconButton(onClick = { deletingCategory = cat }) {
                            Icon(Icons.Filled.Delete, contentDescription = "Delete category", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }

    if (showDialog) {
        AddCustomCategoryDialog(
            type = editingCategory?.type ?: activeType,
            existing = editingCategory,
            onSave = {
                onSaveCategory(it)
                showDialog = false
            },
            onDismiss = { showDialog = false }
        )
    }

    deletingCategory?.let { cat ->
        ConfirmDeleteDialog(
            title = "Delete Category?",
            message = "Delete \"${cat.name}\"? Existing transactions remain safe.",
            onConfirm = {
                onDeleteCategory(cat.id)
                deletingCategory = null
            },
            onDismiss = { deletingCategory = null }
        )
    }
}

@Composable
fun ImportExportScreen(
    state: RupeeFlowUiState,
    title: String = "Import / Export & Backup",
    onBack: () -> Unit,
    onExportBackupJson: suspend () -> String,
    onRestoreBackupJson: (String) -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val tokens = RupeeFlowThemeTokens.colors
    val datePattern = state.settings.dateFormat.pattern
    val currency = state.settings.currency

    val createBackupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    val json = onExportBackupJson()
                    context.contentResolver.openOutputStream(uri)?.use { it.write(json.toByteArray(Charsets.UTF_8)) }
                }.onSuccess { onShowMessage("Full JSON backup saved") }
                    .onFailure { onShowMessage("Backup failed: ${it.message}") }
            }
        }
    }

    val restoreBackupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                        ?: error("Unable to read file")
                }.onSuccess { onRestoreBackupJson(it) }
                    .onFailure { onShowMessage("Restore failed: ${it.message}") }
            }
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(tokens.canvas),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 48.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .clickable { onBack() },
                    shape = CircleShape,
                    color = tokens.pill
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", modifier = Modifier.size(20.dp))
                    }
                }
                Column {
                    Text(title, style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold))
                    Text("Backup JSON, restore data, or export PDF / Excel / CSV", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        // Full Local Backup & Restore
        item {
            RupeeFlowCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Full JSON Backup & Restore", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                    Text(
                        text = "Includes all Expenses, Income, Accounts, Categories, Budgets, Repeats, Udhar Khata Contacts & Entries, and Groups.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = { createBackupLauncher.launch("HisabKhataAI_Backup_${System.currentTimeMillis()}.json") },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.Backup, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Save Backup")
                        }
                        OutlinedButton(
                            onClick = { restoreBackupLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Restore JSON")
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                val json = onExportBackupJson()
                                val file = ExportManager.writeTextExportFile(context, "HisabKhataAI_FullBackup_${System.currentTimeMillis()}.json", json)
                                ExportManager.shareFile(context, file, "application/json", "Share JSON Backup")
                                onShowMessage("Backup ready to share")
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Share Backup JSON File")
                    }
                }
            }
        }

        // Export Financial Statements
        item {
            RupeeFlowCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Export All Transactions (${state.allTransactions.size})", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                    Button(
                        onClick = {
                            val file = ExportManager.generatePdfReportFile(
                                context = context,
                                reportTitle = "Complete Financial Statement",
                                periodLabel = "All Time",
                                transactions = state.allTransactions,
                                categoryMap = state.categoryMap,
                                accountMap = state.accountMap,
                                currency = currency,
                                datePattern = datePattern
                            )
                            ExportManager.shareFile(context, file, "application/pdf", "Share PDF Statement")
                            onShowMessage("PDF statement exported")
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Export Complete PDF Statement")
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = {
                                val xml = ExportManager.generateExcelSpreadsheetXml(
                                    reportTitle = "Complete Financial Statement",
                                    transactions = state.allTransactions,
                                    categoryMap = state.categoryMap,
                                    accountMap = state.accountMap,
                                    currency = currency,
                                    datePattern = datePattern
                                )
                                val file = ExportManager.writeTextExportFile(context, "HisabKhataAI_All_${System.currentTimeMillis()}.xls", xml)
                                ExportManager.shareFile(context, file, "application/vnd.ms-excel", "Share Excel")
                                onShowMessage("Excel workbook exported")
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.TableChart, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Excel (.xls)")
                        }
                        OutlinedButton(
                            onClick = {
                                val csv = ExportManager.generateCsvContent(
                                    transactions = state.allTransactions,
                                    categoryMap = state.categoryMap,
                                    accountMap = state.accountMap,
                                    datePattern = datePattern
                                )
                                val file = ExportManager.writeTextExportFile(context, "HisabKhataAI_All_${System.currentTimeMillis()}.csv", csv)
                                ExportManager.shareFile(context, file, "text/csv", "Share CSV")
                                onShowMessage("CSV exported")
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.Description, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("CSV")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun HelpSupportScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }
    val tokens = RupeeFlowThemeTokens.colors

    val guides = listOf(
        "Quick Transaction (+) Button" to "Tap the green (+) button in the center of the bottom bar anytime to Add Expense, Add Income, Lend Money, Borrow Money, or Record Payments Received/Given.",
        "Smart Expense Entry" to "Type an amount or tap +₹50/+₹100/+₹500/+₹1,000, add an optional note (e.g., Chai, Petrol, Electricity Bill) for automatic category suggestions, and attach a photo or PDF bill.",
        "Udhar Khata (Len-Den)" to "Add friends manually or import from phone contacts. Partial repayments automatically update the remaining balance without falsely marking the account as Settled. Tap Mark as Settled only when fully squared up.",
        "Groups & Bill Splitting" to "Create groups inside Len-Den → Groups or More → Groups. Split expenses Equally, by Custom Amounts, or by Percentages. Simplified settlements show the fewest payments needed to settle up.",
        "Repeats (Recurring Entries)" to "Set Daily, Weekly, Monthly, Yearly, or Custom schedules with optional End Dates. Pause, resume, or trigger due items without duplicate entries.",
        "Privacy & Local Storage" to "All your records stay safely on your device in a local database. Use More → Backup & Restore to save or restore a full JSON backup whenever you switch phones."
    )

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(tokens.canvas),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 48.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .clickable { onBack() },
                    shape = CircleShape,
                    color = tokens.pill
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", modifier = Modifier.size(20.dp))
                    }
                }
                Column {
                    Text("Help & Support", style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold))
                    Text("How to get the most out of Hisab Khata-AI", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        items(guides) { (heading, body) ->
            RupeeFlowCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 18.dp, contentPadding = 16.dp) {
                Text(heading, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.height(6.dp))
                Text(body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        item {
            RupeeFlowCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 18.dp, contentPadding = 16.dp) {
                Text("Hisab Khata-AI", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                Spacer(Modifier.height(4.dp))
                Text("Created & Developed by Hamiflab", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                Text("Package: com.hisabkhataai.hamiflab", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
