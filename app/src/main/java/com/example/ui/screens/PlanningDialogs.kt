package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.AccountEntity
import com.example.data.local.BudgetEntity
import com.example.data.local.CategoryEntity
import com.example.data.local.RecurringRuleEntity
import com.example.data.local.SavingsGoalEntity
import com.example.data.model.AccountType
import com.example.data.model.BudgetPeriod
import com.example.data.model.CurrencyOption
import com.example.data.model.PaymentMethod
import com.example.data.model.RecurrenceFrequency
import com.example.data.model.TransactionType
import com.example.ui.components.RupeeFlowDatePickerDialog
import com.example.ui.theme.RupeeFlowThemeTokens
import com.example.util.DateUtils

@Composable
fun AccountEditorDialog(
    existing: AccountEntity?,
    currency: CurrencyOption,
    onSave: (AccountEntity) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var selectedType by remember {
        mutableStateOf(AccountType.entries.firstOrNull { it.name == existing?.type } ?: AccountType.SAVINGS_BANK)
    }
    var openingBalText by remember {
        mutableStateOf(existing?.openingBalance?.toString() ?: "0")
    }
    var note by remember { mutableStateOf(existing?.note ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Add Financial Account" else "Edit Account") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Account Name") },
                    placeholder = { Text("e.g., HDFC Savings, ICICI Credit, Cash") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Account Type", style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(AccountType.entries) { type ->
                        FilterChip(
                            selected = selectedType == type,
                            onClick = { selectedType = type },
                            label = { Text(type.label) }
                        )
                    }
                }
                OutlinedTextField(
                    value = openingBalText,
                    onValueChange = { openingBalText = it.filter { c -> c.isDigit() || c == '.' || c == '-' } },
                    label = { Text("Opening Balance (${currency.symbol})") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Notes (Optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isNotBlank()) {
                        onSave(
                            existing?.copy(
                                name = name.trim(),
                                type = selectedType.name,
                                openingBalance = openingBalText.toDoubleOrNull() ?: 0.0,
                                note = note.trim()
                            ) ?: AccountEntity(
                                name = name.trim(),
                                type = selectedType.name,
                                openingBalance = openingBalText.toDoubleOrNull() ?: 0.0,
                                note = note.trim()
                            )
                        )
                    }
                }
            ) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun BudgetEditorDialog(
    existing: BudgetEntity?,
    expenseCategories: List<CategoryEntity>,
    currency: CurrencyOption,
    datePattern: String,
    onSave: (BudgetEntity) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var limitText by remember { mutableStateOf(existing?.amountLimit?.toLong()?.toString() ?: "") }
    var selectedCategoryId by remember { mutableStateOf(existing?.categoryId) }
    var selectedPeriod by remember {
        mutableStateOf(BudgetPeriod.entries.firstOrNull { it.name == existing?.periodType } ?: BudgetPeriod.MONTHLY)
    }
    var customStart by remember { mutableLongStateOf(existing?.customStartMillis ?: DateUtils.startOfDay(System.currentTimeMillis())) }
    var customEnd by remember { mutableLongStateOf(existing?.customEndMillis ?: (System.currentTimeMillis() + 30L * 86_400_000L)) }
    var pickingStart by remember { mutableStateOf(false) }
    var pickingEnd by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Create Budget" else "Edit Budget") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Budget Title") },
                    placeholder = { Text("e.g., Monthly Food Budget") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = limitText,
                    onValueChange = { limitText = it.filter { c -> c.isDigit() || c == '.' } },
                    label = { Text("Spending Limit (${currency.symbol})") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Period", style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(BudgetPeriod.entries) { p ->
                        FilterChip(
                            selected = selectedPeriod == p,
                            onClick = { selectedPeriod = p },
                            label = { Text(p.label) }
                        )
                    }
                }
                if (selectedPeriod == BudgetPeriod.CUSTOM) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { pickingStart = true },
                            shape = RoundedCornerShape(10.dp),
                            color = RupeeFlowThemeTokens.colors.pill
                        ) {
                            Text(
                                "From: ${DateUtils.formatDate(customStart, datePattern)}",
                                style = MaterialTheme.typography.labelMedium,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { pickingEnd = true },
                            shape = RoundedCornerShape(10.dp),
                            color = RupeeFlowThemeTokens.colors.pill
                        ) {
                            Text(
                                "To: ${DateUtils.formatDate(customEnd, datePattern)}",
                                style = MaterialTheme.typography.labelMedium,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                }
                Text("Scope (Overall or Category)", style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    item {
                        FilterChip(
                            selected = selectedCategoryId == null,
                            onClick = { selectedCategoryId = null },
                            label = { Text("Overall Limit") }
                        )
                    }
                    items(expenseCategories) { cat ->
                        FilterChip(
                            selected = selectedCategoryId == cat.id,
                            onClick = { selectedCategoryId = cat.id },
                            label = { Text(cat.name) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amt = limitText.toDoubleOrNull() ?: 0.0
                    if (amt > 0.0) {
                        val finalName = name.trim().ifEmpty {
                            val catName = expenseCategories.firstOrNull { it.id == selectedCategoryId }?.name ?: "Overall"
                            "${selectedPeriod.label} $catName Budget"
                        }
                        onSave(
                            existing?.copy(
                                name = finalName,
                                categoryId = selectedCategoryId,
                                amountLimit = amt,
                                periodType = selectedPeriod.name,
                                customStartMillis = if (selectedPeriod == BudgetPeriod.CUSTOM) customStart else null,
                                customEndMillis = if (selectedPeriod == BudgetPeriod.CUSTOM) customEnd else null
                            ) ?: BudgetEntity(
                                name = finalName,
                                categoryId = selectedCategoryId,
                                amountLimit = amt,
                                periodType = selectedPeriod.name,
                                customStartMillis = if (selectedPeriod == BudgetPeriod.CUSTOM) customStart else null,
                                customEndMillis = if (selectedPeriod == BudgetPeriod.CUSTOM) customEnd else null
                            )
                        )
                    }
                }
            ) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )

    if (pickingStart) {
        RupeeFlowDatePickerDialog(customStart, { customStart = it; pickingStart = false }, { pickingStart = false })
    }
    if (pickingEnd) {
        RupeeFlowDatePickerDialog(customEnd, { customEnd = it; pickingEnd = false }, { pickingEnd = false })
    }
}

@Composable
fun RecurringEditorDialog(
    existing: RecurringRuleEntity?,
    categories: List<CategoryEntity>,
    accounts: List<AccountEntity>,
    currency: CurrencyOption,
    datePattern: String,
    onSave: (RecurringRuleEntity) -> Unit,
    onDismiss: () -> Unit
) {
    var title by remember { mutableStateOf(existing?.title ?: "") }
    var amountText by remember { mutableStateOf(existing?.amount?.toString() ?: "") }
    var type by remember { mutableStateOf(existing?.type ?: TransactionType.EXPENSE.name) }
    var categoryId by remember { mutableStateOf(existing?.categoryId ?: categories.firstOrNull { it.type == type }?.id) }
    var accountId by remember { mutableLongStateOf(existing?.accountId ?: accounts.firstOrNull()?.id ?: 1L) }
    var frequency by remember {
        mutableStateOf(RecurrenceFrequency.entries.firstOrNull { it.name == existing?.frequency } ?: RecurrenceFrequency.MONTHLY)
    }
    var customDays by remember { mutableStateOf((existing?.customIntervalDays ?: 30).toString()) }
    var nextDueMillis by remember { mutableLongStateOf(existing?.nextDueDateMillis ?: System.currentTimeMillis()) }
    var endDateMillis by remember { mutableStateOf(existing?.endDateMillis) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showEndDatePicker by remember { mutableStateOf(false) }

    val filteredCats = categories.filter { it.type == type }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "New Recurring Rule" else "Edit Recurring Rule") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(TransactionType.EXPENSE, TransactionType.INCOME).forEach { t ->
                        FilterChip(
                            selected = type == t.name,
                            onClick = {
                                type = t.name
                                categoryId = categories.firstOrNull { it.type == t.name }?.id
                            },
                            label = { Text(t.label) }
                        )
                    }
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Title (e.g., Monthly Rent, Salary, EMI)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it.filter { c -> c.isDigit() || c == '.' } },
                    label = { Text("Amount (${currency.symbol})") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Frequency", style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(RecurrenceFrequency.entries) { f ->
                        FilterChip(
                            selected = frequency == f,
                            onClick = { frequency = f },
                            label = { Text(f.label) }
                        )
                    }
                }
                if (frequency == RecurrenceFrequency.CUSTOM_DAYS) {
                    OutlinedTextField(
                        value = customDays,
                        onValueChange = { customDays = it.filter { c -> c.isDigit() } },
                        label = { Text("Every N Days") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showDatePicker = true },
                    shape = RoundedCornerShape(10.dp),
                    color = RupeeFlowThemeTokens.colors.pill
                ) {
                    Text(
                        text = "Start / Next Due: ${DateUtils.formatDate(nextDueMillis, datePattern)}",
                        style = MaterialTheme.typography.titleSmall,
                        modifier = Modifier.padding(12.dp)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { showEndDatePicker = true },
                        shape = RoundedCornerShape(10.dp),
                        color = RupeeFlowThemeTokens.colors.pill
                    ) {
                        Text(
                            text = if (endDateMillis != null) {
                                "End Date: ${DateUtils.formatDate(endDateMillis!!, datePattern)}"
                            } else {
                                "End Date: Optional (Tap to set)"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                    if (endDateMillis != null) {
                        TextButton(onClick = { endDateMillis = null }) { Text("Clear") }
                    }
                }
                Text("Category", style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(filteredCats) { c ->
                        FilterChip(
                            selected = categoryId == c.id,
                            onClick = { categoryId = c.id },
                            label = { Text(c.name) }
                        )
                    }
                }
                Text("Account", style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(accounts) { a ->
                        FilterChip(
                            selected = accountId == a.id,
                            onClick = { accountId = a.id },
                            label = { Text(a.name) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amt = amountText.toDoubleOrNull() ?: 0.0
                    if (title.isNotBlank() && amt > 0.0) {
                        onSave(
                            existing?.copy(
                                title = title.trim(),
                                amount = amt,
                                type = type,
                                categoryId = categoryId,
                                accountId = accountId,
                                frequency = frequency.name,
                                customIntervalDays = customDays.toIntOrNull()?.coerceAtLeast(1) ?: 30,
                                nextDueDateMillis = nextDueMillis,
                                endDateMillis = endDateMillis
                            ) ?: RecurringRuleEntity(
                                title = title.trim(),
                                amount = amt,
                                type = type,
                                categoryId = categoryId,
                                accountId = accountId,
                                paymentMethod = PaymentMethod.UPI.name,
                                frequency = frequency.name,
                                customIntervalDays = customDays.toIntOrNull()?.coerceAtLeast(1) ?: 30,
                                nextDueDateMillis = nextDueMillis,
                                endDateMillis = endDateMillis
                            )
                        )
                    }
                },
                enabled = title.isNotBlank() && (amountText.toDoubleOrNull() ?: 0.0) > 0.0
            ) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )

    if (showDatePicker) {
        RupeeFlowDatePickerDialog(nextDueMillis, { nextDueMillis = it; showDatePicker = false }, { showDatePicker = false })
    }
    if (showEndDatePicker) {
        RupeeFlowDatePickerDialog(
            initialMillis = endDateMillis ?: (nextDueMillis + 90L * 86_400_000L),
            onDateSelected = { endDateMillis = it; showEndDatePicker = false },
            onDismiss = { showEndDatePicker = false }
        )
    }
}

@Composable
fun SavingsGoalEditorDialog(
    existing: SavingsGoalEntity?,
    currency: CurrencyOption,
    datePattern: String,
    onSave: (SavingsGoalEntity) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var targetText by remember { mutableStateOf(existing?.targetAmount?.toLong()?.toString() ?: "") }
    var currentText by remember { mutableStateOf(existing?.currentAmount?.toLong()?.toString() ?: "0") }
    var targetDateMillis by remember {
        mutableLongStateOf(existing?.targetDateMillis ?: (System.currentTimeMillis() + 180L * 86_400_000L))
    }
    var notes by remember { mutableStateOf(existing?.notes ?: "") }
    var showDatePicker by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Create Savings Goal" else "Edit Savings Goal") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Goal Name") },
                    placeholder = { Text("Emergency Fund, New Vehicle, Home, Vacation") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = targetText,
                    onValueChange = { targetText = it.filter { c -> c.isDigit() || c == '.' } },
                    label = { Text("Target Amount (${currency.symbol})") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = currentText,
                    onValueChange = { currentText = it.filter { c -> c.isDigit() || c == '.' } },
                    label = { Text("Current Savings (${currency.symbol})") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showDatePicker = true },
                    shape = RoundedCornerShape(10.dp),
                    color = RupeeFlowThemeTokens.colors.pill
                ) {
                    Text(
                        text = "Target Date: ${DateUtils.formatDate(targetDateMillis, datePattern)}",
                        style = MaterialTheme.typography.titleSmall,
                        modifier = Modifier.padding(12.dp)
                    )
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes (Optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val target = targetText.toDoubleOrNull() ?: 0.0
                    val curr = currentText.toDoubleOrNull() ?: 0.0
                    if (name.isNotBlank() && target > 0.0) {
                        onSave(
                            existing?.copy(
                                name = name.trim(),
                                targetAmount = target,
                                currentAmount = curr,
                                targetDateMillis = targetDateMillis,
                                notes = notes.trim()
                            ) ?: SavingsGoalEntity(
                                name = name.trim(),
                                targetAmount = target,
                                currentAmount = curr,
                                targetDateMillis = targetDateMillis,
                                notes = notes.trim()
                            )
                        )
                    }
                }
            ) { Text("Save Goal") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )

    if (showDatePicker) {
        RupeeFlowDatePickerDialog(targetDateMillis, { targetDateMillis = it; showDatePicker = false }, { showDatePicker = false })
    }
}

@Composable
fun GoalContributionDialog(
    goal: SavingsGoalEntity,
    currency: CurrencyOption,
    onContribute: (Double) -> Unit,
    onDismiss: () -> Unit
) {
    var deltaText by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Savings to ${goal.name}") },
        text = {
            OutlinedTextField(
                value = deltaText,
                onValueChange = { deltaText = it.filter { c -> c.isDigit() || c == '.' || c == '-' } },
                label = { Text("Contribution Amount (${currency.symbol})") },
                placeholder = { Text("Enter positive to add, negative to withdraw") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            Button(
                onClick = {
                    val amt = deltaText.toDoubleOrNull() ?: 0.0
                    if (amt != 0.0) onContribute(amt)
                }
            ) { Text("Update") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
