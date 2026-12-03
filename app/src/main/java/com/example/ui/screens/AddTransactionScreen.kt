package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material3.AlertDialog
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
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.AccountEntity
import com.example.data.local.CategoryEntity
import com.example.data.local.RecurringRuleEntity
import com.example.data.local.TransactionEntity
import com.example.data.model.PaymentMethod
import com.example.data.model.RecurrenceFrequency
import com.example.data.model.TransactionType
import com.example.ui.components.AdMobBannerSection
import com.example.ui.components.RupeeFlowCard
import com.example.ui.components.RupeeFlowDatePickerDialog
import com.example.ui.components.RupeeFlowSegmentedTabs
import com.example.ui.components.SegmentTabItem
import com.example.ui.theme.RupeeFlowThemeTokens
import com.example.util.AdMobConfig
import com.example.util.SmartCategorySuggester
import com.example.viewmodel.RupeeFlowUiState

/**
 * Dedicated Quick Expense Entry Screen.
 * Clean single heading ("Add Expense" / "Edit Expense"), prominent Amount input,
 * optional Note/Description with smart category detection, icon-based Smart Category cards,
 * Date selector (default Today), optional Photo & Bill/PDF attachments, and disabled Save
 * button until minimum required information (Amount > 0) is entered.
 */
@Composable
fun AddExpenseScreen(
    state: RupeeFlowUiState,
    editingTransaction: TransactionEntity?,
    initialCaptureMode: String = "manual",
    onSave: (TransactionEntity, RecurringRuleEntity?) -> Unit,
    onAddCustomCategory: (CategoryEntity) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onClose() }

    val tokens = RupeeFlowThemeTokens.colors
    val currency = state.settings.currency
    val expenseCategories = state.expenseCategories

    var captureMode by remember(initialCaptureMode) { mutableStateOf(initialCaptureMode) }
    var hasScanResult by remember { mutableStateOf(false) }
    var amountText by remember(editingTransaction) {
        mutableStateOf(
            editingTransaction?.amount?.let {
                if (it % 1.0 == 0.0) it.toLong().toString() else it.toString()
            } ?: ""
        )
    }
    var descriptionText by remember(editingTransaction) { mutableStateOf(editingTransaction?.title ?: "") }
    var userPinnedCategory by remember(editingTransaction) { mutableStateOf(editingTransaction != null) }
    var selectedCategoryId by remember(editingTransaction, expenseCategories) {
        mutableStateOf(editingTransaction?.categoryId ?: expenseCategories.firstOrNull()?.id)
    }
    var selectedSubcategory by remember(editingTransaction) { mutableStateOf(editingTransaction?.subcategory ?: "") }
    var selectedDateMillis by remember(editingTransaction) {
        mutableLongStateOf(editingTransaction?.dateMillis ?: System.currentTimeMillis())
    }

    var showAdvanced by remember(editingTransaction) { mutableStateOf(false) }
    var selectedAccountId by remember(editingTransaction, state.accounts) {
        mutableLongStateOf(editingTransaction?.accountId ?: state.accounts.firstOrNull()?.account?.id ?: 1L)
    }
    var selectedPaymentMethod by remember(editingTransaction) {
        mutableStateOf(
            PaymentMethod.entries.firstOrNull { it.name == editingTransaction?.paymentMethod } ?: PaymentMethod.UPI
        )
    }
    var notesText by remember(editingTransaction) { mutableStateOf(editingTransaction?.notes ?: "") }
    var tagsText by remember(editingTransaction) { mutableStateOf(editingTransaction?.tags ?: "") }
    var referenceText by remember(editingTransaction) { mutableStateOf(editingTransaction?.referenceNumber ?: "") }
    var taxText by remember(editingTransaction) {
        mutableStateOf(if ((editingTransaction?.taxAmount ?: 0.0) > 0.0) editingTransaction!!.taxAmount.toString() else "")
    }
    var receiptUri by remember(editingTransaction) { mutableStateOf(editingTransaction?.receiptUri ?: "") }
    var receiptMime by remember(editingTransaction) { mutableStateOf(editingTransaction?.receiptMimeType ?: "") }
    var isRecurring by remember { mutableStateOf(false) }
    var recurringFreq by remember { mutableStateOf(RecurrenceFrequency.MONTHLY) }
    var customIntervalDays by remember { mutableStateOf("30") }

    var showDatePicker by remember { mutableStateOf(false) }
    var showAllCategoriesSheet by remember { mutableStateOf(false) }
    var showCustomCategoryDialog by remember { mutableStateOf(false) }

    val suggestion = remember(descriptionText, expenseCategories, state.allTransactions) {
        SmartCategorySuggester.suggest(
            description = descriptionText,
            type = TransactionType.EXPENSE,
            categories = expenseCategories,
            history = state.allTransactions
        )
    }

    LaunchedEffect(suggestion.recommended?.id, suggestion.hasConfidentMatch) {
        if (!userPinnedCategory && suggestion.recommended != null) {
            selectedCategoryId = suggestion.recommended.id
            selectedSubcategory = ""
        }
    }

    val selectedCategory = expenseCategories.firstOrNull { it.id == selectedCategoryId }
        ?: suggestion.recommended
        ?: expenseCategories.firstOrNull()

    val inlineDetectedAmount = remember(descriptionText, amountText) {
        if (amountText.isBlank()) SmartCategorySuggester.extractInlineAmount(descriptionText) else null
    }

    val effectiveAmount = amountText.toDoubleOrNull() ?: inlineDetectedAmount ?: 0.0
    val canSave = effectiveAmount > 0.0 && selectedCategory != null

    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
        if (uri != null) {
            receiptUri = uri.toString()
            receiptMime = "image/*"
        }
    }
    val pdfPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            receiptUri = uri.toString()
            receiptMime = "application/pdf"
        }
    }

    fun triggerSave() {
        if (!canSave) return
        val cleanedTitle = descriptionText.trim()
            .ifEmpty { selectedCategory?.name ?: "Expense" }

        val tx = TransactionEntity(
            id = editingTransaction?.id ?: 0L,
            title = cleanedTitle,
            amount = effectiveAmount,
            type = TransactionType.EXPENSE.name,
            dateMillis = selectedDateMillis,
            categoryId = selectedCategory?.id,
            subcategory = selectedSubcategory,
            accountId = selectedAccountId,
            toAccountId = null,
            paymentMethod = selectedPaymentMethod.name,
            source = cleanedTitle,
            notes = notesText.trim(),
            tags = tagsText.trim(),
            referenceNumber = referenceText.trim(),
            receiptUri = receiptUri,
            receiptMimeType = receiptMime,
            taxAmount = taxText.toDoubleOrNull() ?: 0.0,
            recurringRuleId = editingTransaction?.recurringRuleId,
            recurringPeriodKey = editingTransaction?.recurringPeriodKey,
            createdAt = editingTransaction?.createdAt ?: System.currentTimeMillis()
        )

        val recurringRule = if (isRecurring && editingTransaction == null) {
            RecurringRuleEntity(
                title = cleanedTitle,
                amount = effectiveAmount,
                type = TransactionType.EXPENSE.name,
                categoryId = selectedCategory?.id,
                subcategory = selectedSubcategory,
                accountId = selectedAccountId,
                paymentMethod = selectedPaymentMethod.name,
                frequency = recurringFreq.name,
                customIntervalDays = customIntervalDays.toIntOrNull()?.coerceAtLeast(1) ?: 30,
                nextDueDateMillis = selectedDateMillis,
                notes = notesText.trim()
            )
        } else null

        onSave(tx, recurringRule)
        onClose()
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
        item {
            EntryScreenTopBar(
                title = if (editingTransaction != null) "Edit Expense" else "Add Expense",
                onBack = onClose
            )
        }

        item {
            RupeeFlowSegmentedTabs(
                items = listOf(
                    SegmentTabItem("manual", "Manual", Icons.Filled.EditNote),
                    SegmentTabItem("voice", "Voice AI", Icons.Filled.Mic),
                    SegmentTabItem("scan", "AI Scan", Icons.Filled.DocumentScanner)
                ),
                selectedId = captureMode,
                onSelect = { captureMode = it }
            )
        }

        when (captureMode) {
            "voice" -> {
                item {
                    VoiceAiCaptureSection(
                        state = state,
                        onApplyParsed = { parsed ->
                            if (parsed.amount > 0.0) {
                                amountText = if (parsed.amount % 1.0 == 0.0) parsed.amount.toLong().toString() else parsed.amount.toString()
                            }
                            descriptionText = parsed.title
                            selectedDateMillis = parsed.dateMillis
                            if (parsed.matchedCategoryId != null) {
                                selectedCategoryId = parsed.matchedCategoryId
                                userPinnedCategory = true
                            }
                            selectedPaymentMethod = parsed.paymentMethod
                            captureMode = "manual"
                        },
                        onQuickSaveParsed = { parsed ->
                            val fallbackCat = parsed.matchedCategoryId ?: expenseCategories.firstOrNull()?.id
                            val tx = TransactionEntity(
                                title = parsed.title,
                                amount = parsed.amount,
                                type = TransactionType.EXPENSE.name,
                                dateMillis = parsed.dateMillis,
                                categoryId = fallbackCat,
                                accountId = selectedAccountId,
                                paymentMethod = parsed.paymentMethod.name,
                                notes = "Voice entry: ${parsed.rawTranscript}"
                            )
                            onSave(tx, null)
                            onClose()
                        }
                    )
                }
            }

            "scan" -> {
                item {
                    ReceiptAiScanSection(
                        state = state,
                        onApplyScanned = { scanned, uriStr, mime ->
                            descriptionText = scanned.merchantName
                            if (scanned.totalAmount > 0.0) amountText = scanned.totalAmount.toString()
                            if (scanned.taxAmount > 0.0) taxText = scanned.taxAmount.toString()
                            selectedDateMillis = scanned.dateMillis
                            selectedPaymentMethod = scanned.paymentMethod
                            if (scanned.suggestedCategoryId != null) {
                                selectedCategoryId = scanned.suggestedCategoryId
                                userPinnedCategory = true
                            }
                            if (scanned.recognizedItems.isNotEmpty()) {
                                notesText = "Items: ${scanned.recognizedItems.joinToString(", ")}"
                            }
                            receiptUri = uriStr
                            receiptMime = mime
                            captureMode = "manual"
                        },
                        onSaveScannedDirectly = { scanned, uriStr, mime ->
                            val tx = TransactionEntity(
                                title = scanned.merchantName,
                                amount = scanned.totalAmount,
                                type = TransactionType.EXPENSE.name,
                                dateMillis = scanned.dateMillis,
                                categoryId = scanned.suggestedCategoryId ?: expenseCategories.firstOrNull()?.id,
                                accountId = selectedAccountId,
                                paymentMethod = scanned.paymentMethod.name,
                                source = scanned.merchantName,
                                notes = if (scanned.recognizedItems.isNotEmpty()) {
                                    "Items: ${scanned.recognizedItems.joinToString(", ")}"
                                } else "Scanned receipt",
                                receiptUri = uriStr,
                                receiptMimeType = mime,
                                taxAmount = scanned.taxAmount
                            )
                            onSave(tx, null)
                            onClose()
                        },
                        onScanResultChanged = { hasScanResult = it }
                    )
                }
            }

            else -> {
                // 1. Prominent Amount Input with +₹50, +₹100, +₹500, +₹1,000
                item {
                    ProminentAmountCard(
                        label = "ENTER AMOUNT",
                        amountText = amountText,
                        onAmountChange = { amountText = it },
                        currency = currency,
                        quickAmounts = listOf(50, 100, 500, 1000)
                    )
                }

                // 2. Optional Note / Description
                item {
                    RupeeFlowCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 20.dp, contentPadding = 16.dp) {
                        OutlinedTextField(
                            value = descriptionText,
                            onValueChange = {
                                descriptionText = it
                                if (it.isBlank()) userPinnedCategory = false
                            },
                            label = { Text("Note / Description (Optional)") },
                            placeholder = { Text("e.g., Chai 40, Petrol 500, Grocery 800") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("title_input")
                        )

                        if (inlineDetectedAmount != null) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Surface(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable {
                                        amountText = if (inlineDetectedAmount % 1.0 == 0.0) {
                                            inlineDetectedAmount.toLong().toString()
                                        } else {
                                            inlineDetectedAmount.toString()
                                        }
                                    },
                                shape = CircleShape,
                                color = tokens.mintSoftSurface
                            ) {
                                Text(
                                    text = "Use amount: ${currency.symbol}${if (inlineDetectedAmount % 1.0 == 0.0) inlineDetectedAmount.toLong() else inlineDetectedAmount}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = tokens.positive,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }

                // 3. Smart Icon-Based Category Selection + View All Searchable Picker
                item {
                    SmartCategorySuggestionSection(
                        selectedCategory = selectedCategory,
                        selectedSubcategory = selectedSubcategory,
                        suggestion = suggestion,
                        onSelectCategory = { cat ->
                            selectedCategoryId = cat.id
                            selectedSubcategory = ""
                            userPinnedCategory = true
                        },
                        onSelectSubcategory = { selectedSubcategory = it },
                        onOpenAllCategories = { showAllCategoriesSheet = true }
                    )
                }

                // 4. Date Selection (Default Today)
                item {
                    CompactDateRow(
                        dateMillis = selectedDateMillis,
                        datePattern = state.settings.dateFormat.pattern,
                        onClick = { showDatePicker = true }
                    )
                }

                // 5. Optional Photo & Bill/PDF Attachments
                item {
                    RupeeFlowCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 18.dp, contentPadding = 14.dp) {
                        Text(
                            text = "Attachments (Optional)",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    imagePicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Filled.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Add Photo")
                            }
                            OutlinedButton(
                                onClick = { pdfPicker.launch(arrayOf("application/pdf", "image/*")) },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Filled.AttachFile, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Attach Bill")
                            }
                        }
                        if (receiptUri.isNotBlank()) {
                            Spacer(Modifier.height(8.dp))
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = tokens.mintSoftSurface,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Attached (${if (receiptMime.contains("pdf")) "PDF Bill" else "Photo"})",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = tokens.positive
                                    )
                                    TextButton(onClick = {
                                        receiptUri = ""
                                        receiptMime = ""
                                    }) { Text("Remove") }
                                }
                            }
                        }
                    }
                }

                // 6. Optional Additional Details (Collapsed by default)
                item {
                    val activeAccountName = state.accountMap[selectedAccountId]?.name ?: "Account"
                    RupeeFlowCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 20.dp, contentPadding = 16.dp) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { showAdvanced = !showAdvanced }
                                .padding(vertical = 2.dp)
                                .testTag("expense_advanced_toggle"),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "More Details (Optional)",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "$activeAccountName • ${selectedPaymentMethod.shortLabel}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Icon(
                                imageVector = if (showAdvanced) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                contentDescription = if (showAdvanced) "Collapse details" else "Expand details",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }

                        AnimatedVisibility(visible = showAdvanced) {
                            Column(
                                modifier = Modifier.padding(top = 14.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                AccountDropdownField(
                                    label = "Payment Account",
                                    accounts = state.accounts,
                                    selectedAccountId = selectedAccountId,
                                    currency = currency,
                                    onSelect = { selectedAccountId = it }
                                )

                                Text(
                                    text = "Payment Mode",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                PaymentModeChipsRow(
                                    selectedMethod = selectedPaymentMethod,
                                    onSelect = { selectedPaymentMethod = it }
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    OutlinedTextField(
                                        value = referenceText,
                                        onValueChange = { referenceText = it },
                                        label = { Text("Ref / Bill #") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                    OutlinedTextField(
                                        value = tagsText,
                                        onValueChange = { tagsText = it },
                                        label = { Text("Tags") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                }

                                OutlinedTextField(
                                    value = notesText,
                                    onValueChange = { notesText = it },
                                    label = { Text("Extra Notes") },
                                    minLines = 2,
                                    maxLines = 3,
                                    modifier = Modifier.fillMaxWidth()
                                )

                                OutlinedTextField(
                                    value = taxText,
                                    onValueChange = { taxText = it.filter { c -> c.isDigit() || c == '.' } },
                                    label = { Text("Tax / GST Included (Optional)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )

                                if (editingTransaction == null) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(Icons.Filled.Repeat, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                            Column {
                                                Text("Repeat Expense", style = MaterialTheme.typography.titleSmall)
                                                Text("Schedule automatically", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                        }
                                        Switch(checked = isRecurring, onCheckedChange = { isRecurring = it })
                                    }

                                    if (isRecurring) {
                                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            items(RecurrenceFrequency.entries) { freq ->
                                                FilterChip(
                                                    selected = recurringFreq == freq,
                                                    onClick = { recurringFreq = freq },
                                                    label = { Text(freq.label) }
                                                )
                                            }
                                        }
                                        if (recurringFreq == RecurrenceFrequency.CUSTOM_DAYS) {
                                            OutlinedTextField(
                                                value = customIntervalDays,
                                                onValueChange = { customIntervalDays = it.filter { c -> c.isDigit() } },
                                                label = { Text("Repeat every N days") },
                                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                                singleLine = true,
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 7. Save Expense Button (Disabled until minimum info entered)
                item {
                    Button(
                        onClick = { triggerSave() },
                        enabled = canSave,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("save_transaction_button"),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                    ) {
                        Text(
                            text = if (editingTransaction != null) "Update Expense" else "Save Expense",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }
            }
        }
        }

        if (captureMode == "scan") {
            AdMobBannerSection(
                adUnitId = if (hasScanResult) AdMobConfig.RESULT_SCREEN_BANNER_ID else AdMobConfig.AI_SCAN_BANNER_ID,
                testTag = if (hasScanResult) "scan_result_banner_ad" else "ai_scan_banner_ad"
            )
        }
    }

    if (showDatePicker) {
        RupeeFlowDatePickerDialog(
            initialMillis = selectedDateMillis,
            onDateSelected = {
                selectedDateMillis = it
                showDatePicker = false
            },
            onDismiss = { showDatePicker = false }
        )
    }

    if (showAllCategoriesSheet) {
        AllCategoriesBottomSheet(
            title = "All Expense Categories",
            categories = expenseCategories,
            selectedCategoryId = selectedCategory?.id,
            onSelectCategory = { cat ->
                selectedCategoryId = cat.id
                selectedSubcategory = ""
                userPinnedCategory = true
            },
            onCreateCustomCategory = { showCustomCategoryDialog = true },
            onDismiss = { showAllCategoriesSheet = false }
        )
    }

    if (showCustomCategoryDialog) {
        AddCustomCategoryDialog(
            type = TransactionType.EXPENSE.name,
            onSave = { cat ->
                onAddCustomCategory(cat)
                showCustomCategoryDialog = false
            },
            onDismiss = { showCustomCategoryDialog = false }
        )
    }
}

/**
 * Dedicated Income Entry Screen.
 * Complete fields: Amount (₹), Income Title, Income Source / Payer, Category,
 * Description / Notes, Date & Time, Payment Mode (Cash, UPI, Bank Transfer, Card, Cheque, Other),
 * Payment Account (with inline edit account support), Tags, Reference / Bill Number,
 * Attach Photo, Attach PDF, and Optional Recurring Income (Salary, Rent, Business, Other).
 */
@Composable
fun AddIncomeScreen(
    state: RupeeFlowUiState,
    editingTransaction: TransactionEntity?,
    onSave: (TransactionEntity, RecurringRuleEntity?) -> Unit,
    onAddCustomCategory: (CategoryEntity) -> Unit,
    onSaveAccount: (AccountEntity) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onClose() }

    val tokens = RupeeFlowThemeTokens.colors
    val currency = state.settings.currency
    val incomeCategories = state.incomeCategories

    var amountText by remember(editingTransaction) {
        mutableStateOf(
            editingTransaction?.amount?.let {
                if (it % 1.0 == 0.0) it.toLong().toString() else it.toString()
            } ?: ""
        )
    }
    var titleText by remember(editingTransaction) { mutableStateOf(editingTransaction?.title ?: "") }
    var sourceText by remember(editingTransaction) { mutableStateOf(editingTransaction?.source ?: "") }
    var userPinnedCategory by remember(editingTransaction) { mutableStateOf(editingTransaction != null) }
    var selectedCategoryId by remember(editingTransaction, incomeCategories) {
        mutableStateOf(editingTransaction?.categoryId ?: incomeCategories.firstOrNull()?.id)
    }
    var selectedSubcategory by remember(editingTransaction) { mutableStateOf(editingTransaction?.subcategory ?: "") }
    var selectedDateMillis by remember(editingTransaction) {
        mutableLongStateOf(editingTransaction?.dateMillis ?: System.currentTimeMillis())
    }
    var selectedAccountId by remember(editingTransaction, state.accounts) {
        mutableLongStateOf(editingTransaction?.accountId ?: state.accounts.firstOrNull()?.account?.id ?: 1L)
    }
    var selectedPaymentMethod by remember(editingTransaction) {
        mutableStateOf(
            PaymentMethod.entries.firstOrNull { it.name == editingTransaction?.paymentMethod } ?: PaymentMethod.UPI
        )
    }
    var notesText by remember(editingTransaction) { mutableStateOf(editingTransaction?.notes ?: "") }
    var tagsText by remember(editingTransaction) { mutableStateOf(editingTransaction?.tags ?: "") }
    var referenceText by remember(editingTransaction) { mutableStateOf(editingTransaction?.referenceNumber ?: "") }
    var receiptUri by remember(editingTransaction) { mutableStateOf(editingTransaction?.receiptUri ?: "") }
    var receiptMime by remember(editingTransaction) { mutableStateOf(editingTransaction?.receiptMimeType ?: "") }
    var isRecurring by remember { mutableStateOf(false) }
    var recurringFreq by remember { mutableStateOf(RecurrenceFrequency.MONTHLY) }
    var customIntervalDays by remember { mutableStateOf("30") }

    var showDatePicker by remember { mutableStateOf(false) }
    var showAllCategoriesSheet by remember { mutableStateOf(false) }
    var showCustomCategoryDialog by remember { mutableStateOf(false) }
    var editingAccount by remember { mutableStateOf<AccountEntity?>(null) }

    val suggestion = remember(titleText, sourceText, incomeCategories, state.allTransactions) {
        SmartCategorySuggester.suggest(
            description = titleText,
            source = sourceText,
            type = TransactionType.INCOME,
            categories = incomeCategories,
            history = state.allTransactions
        )
    }

    LaunchedEffect(suggestion.recommended?.id, suggestion.hasConfidentMatch) {
        if (!userPinnedCategory && suggestion.recommended != null) {
            selectedCategoryId = suggestion.recommended.id
            selectedSubcategory = ""
        }
    }

    val selectedCategory = incomeCategories.firstOrNull { it.id == selectedCategoryId }
        ?: suggestion.recommended
        ?: incomeCategories.firstOrNull()

    val enteredAmount = amountText.toDoubleOrNull() ?: 0.0
    val canSave = enteredAmount > 0.0

    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
        if (uri != null) {
            receiptUri = uri.toString()
            receiptMime = "image/*"
        }
    }
    val docPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            receiptUri = uri.toString()
            receiptMime = "application/pdf"
        }
    }

    fun triggerSave() {
        if (!canSave) return
        val finalTitle = titleText.trim()
            .ifEmpty { sourceText.trim() }
            .ifEmpty { selectedCategory?.name ?: "Income" }

        val tx = TransactionEntity(
            id = editingTransaction?.id ?: 0L,
            title = finalTitle,
            amount = enteredAmount,
            type = TransactionType.INCOME.name,
            dateMillis = selectedDateMillis,
            categoryId = selectedCategory?.id,
            subcategory = selectedSubcategory,
            accountId = selectedAccountId,
            toAccountId = null,
            paymentMethod = selectedPaymentMethod.name,
            source = sourceText.trim(),
            notes = notesText.trim(),
            tags = tagsText.trim(),
            referenceNumber = referenceText.trim(),
            receiptUri = receiptUri,
            receiptMimeType = receiptMime,
            recurringRuleId = editingTransaction?.recurringRuleId,
            recurringPeriodKey = editingTransaction?.recurringPeriodKey,
            createdAt = editingTransaction?.createdAt ?: System.currentTimeMillis()
        )

        val recurringRule = if (isRecurring && editingTransaction == null) {
            RecurringRuleEntity(
                title = finalTitle,
                amount = enteredAmount,
                type = TransactionType.INCOME.name,
                categoryId = selectedCategory?.id,
                subcategory = selectedSubcategory,
                accountId = selectedAccountId,
                paymentMethod = selectedPaymentMethod.name,
                frequency = recurringFreq.name,
                customIntervalDays = customIntervalDays.toIntOrNull()?.coerceAtLeast(1) ?: 30,
                nextDueDateMillis = selectedDateMillis,
                notes = notesText.trim()
            )
        } else null

        onSave(tx, recurringRule)
        onClose()
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(tokens.canvas),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 48.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            EntryScreenTopBar(
                title = if (editingTransaction != null) "Edit Income" else "Add Income",
                onBack = onClose
            )
        }

        // 1. Amount
        item {
            ProminentAmountCard(
                label = "INCOME AMOUNT",
                amountText = amountText,
                onAmountChange = { amountText = it },
                currency = currency,
                quickAmounts = listOf(500, 1000, 5000, 10000)
            )
        }

        // 2. Income Title, Source/Payer & Notes
        item {
            RupeeFlowCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 20.dp, contentPadding = 16.dp) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = titleText,
                        onValueChange = {
                            titleText = it
                            if (it.isBlank() && sourceText.isBlank()) userPinnedCategory = false
                        },
                        label = { Text("Income Title") },
                        placeholder = { Text("e.g., Monthly Salary, Rent Received, Business") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("income_title_input")
                    )
                    OutlinedTextField(
                        value = sourceText,
                        onValueChange = { sourceText = it },
                        label = { Text("Income Source / Payer") },
                        placeholder = { Text("e.g., Employer, Client, Tenant, Shop") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("income_source_input")
                    )
                    OutlinedTextField(
                        value = notesText,
                        onValueChange = { notesText = it },
                        label = { Text("Description / Notes (Optional)") },
                        minLines = 2,
                        maxLines = 3,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        // 3. Smart Income Category
        item {
            SmartCategorySuggestionSection(
                selectedCategory = selectedCategory,
                selectedSubcategory = selectedSubcategory,
                suggestion = suggestion,
                onSelectCategory = { cat ->
                    selectedCategoryId = cat.id
                    selectedSubcategory = ""
                    userPinnedCategory = true
                },
                onSelectSubcategory = { selectedSubcategory = it },
                onOpenAllCategories = { showAllCategoriesSheet = true }
            )
        }

        // 4. Date
        item {
            CompactDateRow(
                dateMillis = selectedDateMillis,
                datePattern = state.settings.dateFormat.pattern,
                onClick = { showDatePicker = true }
            )
        }

        // 5. Payment Account (with inline edit!) & Payment Mode
        item {
            val selectedAccount = state.accountMap[selectedAccountId]
            RupeeFlowCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 20.dp, contentPadding = 16.dp) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AccountDropdownField(
                            label = "Payment Account",
                            accounts = state.accounts,
                            selectedAccountId = selectedAccountId,
                            currency = currency,
                            onSelect = { selectedAccountId = it },
                            highlightMint = true,
                            modifier = Modifier.weight(1f)
                        )
                        if (selectedAccount != null) {
                            IconButton(
                                onClick = { editingAccount = selectedAccount },
                                modifier = Modifier.testTag("edit_selected_account_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Edit,
                                    contentDescription = "Edit payment account details",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }

                    Text(
                        text = "Payment Mode",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    PaymentModeChipsRow(
                        selectedMethod = selectedPaymentMethod,
                        onSelect = { selectedPaymentMethod = it }
                    )
                }
            }
        }

        // 6. Tags, Reference, Attachments & Recurring Income
        item {
            RupeeFlowCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 20.dp, contentPadding = 16.dp) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = tagsText,
                            onValueChange = { tagsText = it },
                            label = { Text("Tags") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = referenceText,
                            onValueChange = { referenceText = it },
                            label = { Text("Ref / Bill #") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                imagePicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Attach Photo")
                        }
                        OutlinedButton(
                            onClick = { docPicker.launch(arrayOf("application/pdf", "image/*")) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.AttachFile, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Attach PDF")
                        }
                    }

                    if (receiptUri.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = tokens.mintSoftSurface,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Attached (${if (receiptMime.contains("pdf")) "PDF" else "Photo"})",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = tokens.positive
                                )
                                TextButton(onClick = {
                                    receiptUri = ""
                                    receiptMime = ""
                                }) { Text("Remove") }
                            }
                        }
                    }

                    if (editingTransaction == null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Filled.Repeat, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Column {
                                    Text("Recurring Income", style = MaterialTheme.typography.titleSmall)
                                    Text("Salary, rent or regular business income", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            Switch(checked = isRecurring, onCheckedChange = { isRecurring = it })
                        }

                        if (isRecurring) {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(listOf("Monthly Salary", "Monthly Rent Received", "Regular Business Income")) { preset ->
                                    FilterChip(
                                        selected = titleText.equals(preset, ignoreCase = true),
                                        onClick = {
                                            titleText = preset
                                            recurringFreq = RecurrenceFrequency.MONTHLY
                                        },
                                        label = { Text(preset) }
                                    )
                                }
                            }
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(RecurrenceFrequency.entries) { freq ->
                                    FilterChip(
                                        selected = recurringFreq == freq,
                                        onClick = { recurringFreq = freq },
                                        label = { Text(freq.label) }
                                    )
                                }
                            }
                            if (recurringFreq == RecurrenceFrequency.CUSTOM_DAYS) {
                                OutlinedTextField(
                                    value = customIntervalDays,
                                    onValueChange = { customIntervalDays = it.filter { c -> c.isDigit() } },
                                    label = { Text("Repeat every N days") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }
            }
        }

        // 7. Save Income Button (Disabled until amount > 0)
        item {
            Button(
                onClick = { triggerSave() },
                enabled = canSave,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("save_income_button"),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                Text(
                    text = if (editingTransaction != null) "Update Income" else "Save Income",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            }
        }
    }

    if (showDatePicker) {
        RupeeFlowDatePickerDialog(
            initialMillis = selectedDateMillis,
            onDateSelected = {
                selectedDateMillis = it
                showDatePicker = false
            },
            onDismiss = { showDatePicker = false }
        )
    }

    if (showAllCategoriesSheet) {
        AllCategoriesBottomSheet(
            title = "All Income Categories",
            categories = incomeCategories,
            selectedCategoryId = selectedCategory?.id,
            onSelectCategory = { cat ->
                selectedCategoryId = cat.id
                selectedSubcategory = ""
                userPinnedCategory = true
            },
            onCreateCustomCategory = { showCustomCategoryDialog = true },
            onDismiss = { showAllCategoriesSheet = false }
        )
    }

    if (showCustomCategoryDialog) {
        AddCustomCategoryDialog(
            type = TransactionType.INCOME.name,
            onSave = { cat ->
                onAddCustomCategory(cat)
                showCustomCategoryDialog = false
            },
            onDismiss = { showCustomCategoryDialog = false }
        )
    }

    editingAccount?.let { acc ->
        AccountEditorDialog(
            existing = acc,
            currency = currency,
            onSave = { updated ->
                onSaveAccount(updated)
                editingAccount = null
            },
            onDismiss = { editingAccount = null }
        )
    }
}

@Composable
fun AddCustomCategoryDialog(
    type: String,
    existing: CategoryEntity? = null,
    onSave: (CategoryEntity) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var subcategories by remember { mutableStateOf(existing?.subcategoriesCsv ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Add Custom Category" else "Edit Category") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Category Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = subcategories,
                    onValueChange = { subcategories = it },
                    label = { Text("Subcategories (comma-separated)") },
                    placeholder = { Text("e.g., Snacks, Tea, Delivery") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                enabled = name.isNotBlank(),
                onClick = {
                    if (name.isNotBlank()) {
                        onSave(
                            existing?.copy(
                                name = name.trim(),
                                subcategoriesCsv = subcategories.trim()
                            ) ?: CategoryEntity(
                                name = name.trim(),
                                type = type,
                                subcategoriesCsv = subcategories.trim(),
                                iconName = if (type == TransactionType.INCOME.name) "Payments" else "Category",
                                isDefault = false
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
