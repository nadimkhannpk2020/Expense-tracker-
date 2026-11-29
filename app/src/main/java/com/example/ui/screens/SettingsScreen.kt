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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.local.CategoryEntity
import com.example.data.model.CurrencyOption
import com.example.data.model.DateFormatOption
import com.example.data.model.FinancialYearStart
import com.example.data.model.TransactionType
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.RupeeFlowCard
import com.example.ui.theme.RupeeFlowThemeTokens
import com.example.util.ExportManager
import com.example.viewmodel.RupeeFlowUiState
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    state: RupeeFlowUiState,
    onBack: () -> Unit,
    onSaveProfile: (String, String, String) -> Unit,
    onSelectCurrency: (CurrencyOption) -> Unit,
    onSelectDateFormat: (DateFormatOption) -> Unit,
    onSelectFinancialYear: (FinancialYearStart) -> Unit,
    onSetDarkTheme: (Boolean) -> Unit,
    onSaveCategory: (CategoryEntity) -> Unit,
    onDeleteCategory: (Long) -> Unit,
    onExportBackupJson: suspend () -> String,
    onRestoreBackupJson: (String) -> Unit,
    onResetAllData: () -> Unit,
    onOpenAccounts: () -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val tokens = RupeeFlowThemeTokens.colors
    val settings = state.settings

    var userName by remember(settings.userName) { mutableStateOf(settings.userName) }
    var userEmail by remember(settings.userEmail) { mutableStateOf(settings.userEmail) }
    var appTitle by remember(settings.appTitle) { mutableStateOf(settings.appTitle) }
    var categoryTab by remember { mutableStateOf(TransactionType.EXPENSE.name) }
    var editingCategory by remember { mutableStateOf<CategoryEntity?>(null) }
    var showCategoryDialog by remember { mutableStateOf(false) }
    var deletingCategory by remember { mutableStateOf<CategoryEntity?>(null) }
    var showResetConfirm by remember { mutableStateOf(false) }

    // SAF JSON Backup Save Launcher
    val createBackupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    val json = onExportBackupJson()
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(json.toByteArray(Charsets.UTF_8))
                    }
                }.onSuccess {
                    onShowMessage("Full JSON backup saved successfully")
                }.onFailure {
                    onShowMessage("Backup failed: ${it.message}")
                }
            }
        }
    }

    // SAF JSON Backup Restore Launcher
    val restoreBackupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                        ?: error("Unable to read selected file")
                }.onSuccess { content ->
                    onRestoreBackupJson(content)
                }.onFailure {
                    onShowMessage("Could not open backup file: ${it.message}")
                }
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
        // Header
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .clickable { onBack() }
                        .testTag("settings_back_button"),
                    shape = CircleShape,
                    color = tokens.pill
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", modifier = Modifier.size(20.dp))
                    }
                }
                Column {
                    Text("Settings & Personalization", style = MaterialTheme.typography.headlineSmall)
                    Text("Profile, currency, categories & data backup", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        // 1. User Profile & App Name
        item {
            RupeeFlowCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("User Profile & Branding", style = MaterialTheme.typography.titleMedium)
                    OutlinedTextField(
                        value = userName,
                        onValueChange = { userName = it },
                        label = { Text("Your Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = userEmail,
                        onValueChange = { userEmail = it },
                        label = { Text("Email (Optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = appTitle,
                        onValueChange = { appTitle = it },
                        label = { Text("Application Display Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = { onSaveProfile(userName, userEmail, appTitle) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.testTag("save_profile_button")
                    ) {
                        Text("Save Profile")
                    }
                }
            }
        }

        // 2. Theme, Currency, Date Format, Financial Year
        item {
            RupeeFlowCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text("Appearance & Regional", style = MaterialTheme.typography.titleMedium)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Filled.DarkMode, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Column {
                                Text("Dark Mode", style = MaterialTheme.typography.titleSmall)
                                Text(if (settings.darkTheme) "Dark slate theme active" else "Light RupeeFlow theme active", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Switch(checked = settings.darkTheme, onCheckedChange = onSetDarkTheme)
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Currency (Default: INR ₹1,25,000.00)", style = MaterialTheme.typography.labelLarge)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(CurrencyOption.entries) { opt ->
                                FilterChip(
                                    selected = settings.currency == opt,
                                    onClick = { onSelectCurrency(opt) },
                                    label = { Text("${opt.code} (${opt.symbol.trim()})") }
                                )
                            }
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Date Format", style = MaterialTheme.typography.labelLarge)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(DateFormatOption.entries) { fmt ->
                                FilterChip(
                                    selected = settings.dateFormat == fmt,
                                    onClick = { onSelectDateFormat(fmt) },
                                    label = { Text(fmt.example) }
                                )
                            }
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Financial Year", style = MaterialTheme.typography.labelLarge)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FinancialYearStart.entries.forEach { fy ->
                                FilterChip(
                                    selected = settings.financialYearStart == fy,
                                    onClick = { onSelectFinancialYear(fy) },
                                    label = { Text(fy.label) }
                                )
                            }
                        }
                    }
                }
            }
        }

        // 3. Category & Subcategory Management
        item {
            RupeeFlowCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Category Management", style = MaterialTheme.typography.titleMedium)
                        Button(
                            onClick = {
                                editingCategory = null
                                showCategoryDialog = true
                            },
                            shape = CircleShape,
                            modifier = Modifier.testTag("settings_add_category_button")
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Add")
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = categoryTab == TransactionType.EXPENSE.name,
                            onClick = { categoryTab = TransactionType.EXPENSE.name },
                            label = { Text("Expenses (${state.expenseCategories.size})") }
                        )
                        FilterChip(
                            selected = categoryTab == TransactionType.INCOME.name,
                            onClick = { categoryTab = TransactionType.INCOME.name },
                            label = { Text("Income (${state.incomeCategories.size})") }
                        )
                    }

                    val cats = if (categoryTab == TransactionType.EXPENSE.name) state.expenseCategories else state.incomeCategories
                    cats.forEach { cat ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(tokens.pill)
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(cat.name, style = MaterialTheme.typography.titleSmall)
                                if (cat.subcategoriesCsv.isNotBlank()) {
                                    Text(
                                        text = cat.subcategoriesCsv,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1
                                    )
                                }
                            }
                            Row {
                                IconButton(
                                    onClick = {
                                        editingCategory = cat
                                        showCategoryDialog = true
                                    },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(Icons.Filled.Edit, contentDescription = "Edit category", modifier = Modifier.size(17.dp))
                                }
                                IconButton(
                                    onClick = { deletingCategory = cat },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(Icons.Filled.Delete, contentDescription = "Delete category", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(17.dp))
                                }
                            }
                        }
                    }
                }
            }
        }

        // 4. Data Backup, Restore, Export All & Reset (Section 14)
        item {
            RupeeFlowCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Data Backup, Restore & Export", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "All financial records are stored locally in SQLite (Room) with zero external server requirement. Back up anytime as JSON.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = {
                                createBackupLauncher.launch("HisabKhataAI_Backup_${System.currentTimeMillis()}.json")
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("backup_json_button"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Filled.Backup, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Backup JSON")
                        }

                        OutlinedButton(
                            onClick = {
                                restoreBackupLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("restore_json_button"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Filled.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Restore JSON")
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                scope.launch {
                                    val json = onExportBackupJson()
                                    val file = ExportManager.writeTextExportFile(
                                        context,
                                        "HisabKhataAI_FullBackup_${System.currentTimeMillis()}.json",
                                        json
                                    )
                                    ExportManager.shareFile(context, file, "application/json", "Share JSON Backup")
                                    onShowMessage("Prepared full JSON backup for sharing")
                                }
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Share JSON")
                        }

                        OutlinedButton(
                            onClick = onOpenAccounts,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text("Manage Accounts")
                        }
                    }

                    Spacer(Modifier.height(4.dp))
                    Button(
                        onClick = { showResetConfirm = true },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("reset_all_data_button")
                    ) {
                        Icon(Icons.Filled.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Reset Application Data")
                    }
                }
            }
        }

        // 5. About & Developer Info Card
        item {
            RupeeFlowCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("About Hisab Khata-AI", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "Created & Developed by Hamiflab",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Package ID: com.hisabkhataai.hamiflab  •  Version 1.0",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }

    if (showCategoryDialog) {
        AddCustomCategoryDialog(
            type = editingCategory?.type ?: categoryTab,
            existing = editingCategory,
            onSave = { cat ->
                onSaveCategory(cat)
                showCategoryDialog = false
            },
            onDismiss = { showCategoryDialog = false }
        )
    }

    deletingCategory?.let { cat ->
        ConfirmDeleteDialog(
            title = "Delete Category?",
            message = "Delete \"${cat.name}\"? Existing transactions will remain safely stored.",
            onConfirm = {
                onDeleteCategory(cat.id)
                deletingCategory = null
            },
            onDismiss = { deletingCategory = null }
        )
    }

    if (showResetConfirm) {
        ConfirmDeleteDialog(
            title = "Reset All Application Data?",
            message = "This permanently deletes all transactions, accounts, budgets, recurring schedules, and savings goals. Consider exporting a JSON backup first.",
            confirmLabel = "Reset Everything",
            onConfirm = {
                onResetAllData()
                showResetConfirm = false
            },
            onDismiss = { showResetConfirm = false }
        )
    }
}
