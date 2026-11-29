package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.CategoryEntity
import com.example.data.local.RecurringRuleEntity
import com.example.data.local.TransactionEntity
import com.example.data.model.PaymentMethod
import com.example.data.model.RecurrenceFrequency
import com.example.data.model.TransactionType
import com.example.ui.components.RupeeFlowBrandMark
import com.example.ui.components.RupeeFlowCard
import com.example.ui.components.RupeeFlowDatePickerDialog
import com.example.ui.components.RupeeFlowSegmentedTabs
import com.example.ui.components.SegmentTabItem
import com.example.ui.components.categoryIconFor
import com.example.ui.components.paymentMethodIconFor
import com.example.ui.theme.RupeeFlowThemeTokens
import com.example.util.CurrencyFormatter
import com.example.util.DateUtils
import com.example.viewmodel.RupeeFlowUiState

@Composable
fun AddTransactionScreen(
    state: RupeeFlowUiState,
    editingTransaction: TransactionEntity?,
    initialType: String = TransactionType.EXPENSE.name,
    onSave: (TransactionEntity, RecurringRuleEntity?) -> Unit,
    onAddCustomCategory: (CategoryEntity) -> Unit,
    onOpenSettings: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onClose() }

    val tokens = RupeeFlowThemeTokens.colors
    val currency = state.settings.currency

    var captureMode by remember { mutableStateOf("manual") } // manual | voice | scan
    var txType by remember(editingTransaction, initialType) {
        mutableStateOf(
            TransactionType.entries.firstOrNull {
                it.name == (editingTransaction?.type ?: initialType)
            } ?: TransactionType.EXPENSE
        )
    }

    var amountText by remember(editingTransaction) {
        mutableStateOf(
            editingTransaction?.amount?.let {
                if (it % 1.0 == 0.0) it.toLong().toString() else it.toString()
            } ?: ""
        )
    }
    var titleText by remember(editingTransaction) { mutableStateOf(editingTransaction?.title ?: "") }
    var selectedCategoryId by remember(editingTransaction, state.categories, txType) {
        mutableStateOf(
            editingTransaction?.categoryId ?: state.categories.firstOrNull { it.type == txType.name }?.id
        )
    }
    var selectedSubcategory by remember(editingTransaction) { mutableStateOf(editingTransaction?.subcategory ?: "") }
    var selectedAccountId by remember(editingTransaction, state.accounts) {
        mutableLongStateOf(
            editingTransaction?.accountId ?: state.accounts.firstOrNull()?.account?.id ?: 1L
        )
    }
    var selectedToAccountId by remember(editingTransaction, state.accounts) {
        mutableStateOf(
            editingTransaction?.toAccountId ?: state.accounts.getOrNull(1)?.account?.id
        )
    }
    var selectedPaymentMethod by remember(editingTransaction) {
        mutableStateOf(
            PaymentMethod.entries.firstOrNull { it.name == editingTransaction?.paymentMethod } ?: PaymentMethod.UPI
        )
    }
    var selectedDateMillis by remember(editingTransaction) {
        mutableLongStateOf(editingTransaction?.dateMillis ?: System.currentTimeMillis())
    }
    var sourceText by remember(editingTransaction) { mutableStateOf(editingTransaction?.source ?: "") }
    var notesText by remember(editingTransaction) { mutableStateOf(editingTransaction?.notes ?: "") }
    var tagsText by remember(editingTransaction) { mutableStateOf(editingTransaction?.tags ?: "") }
    var referenceText by remember(editingTransaction) { mutableStateOf(editingTransaction?.referenceNumber ?: "") }
    var taxText by remember(editingTransaction) {
        mutableStateOf(if ((editingTransaction?.taxAmount ?: 0.0) > 0.0) editingTransaction!!.taxAmount.toString() else "")
    }
    var receiptUri by remember(editingTransaction) { mutableStateOf(editingTransaction?.receiptUri ?: "") }
    var receiptMime by remember(editingTransaction) { mutableStateOf(editingTransaction?.receiptMimeType ?: "") }

    // Recurring toggle
    var isRecurring by remember { mutableStateOf(false) }
    var recurringFreq by remember { mutableStateOf(RecurrenceFrequency.MONTHLY) }
    var customIntervalDays by remember { mutableStateOf("30") }

    var showDatePicker by remember { mutableStateOf(false) }
    var showAllCategories by remember { mutableStateOf(false) }
    var showCustomCategoryDialog by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val imagePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            receiptUri = uri.toString()
            receiptMime = "image/*"
        }
    }

    val pdfPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            receiptUri = uri.toString()
            receiptMime = "application/pdf"
        }
    }

    val activeCategories = remember(state.categories, txType) {
        state.categories.filter { it.type == txType.name }
    }
    val selectedCategory = activeCategories.firstOrNull { it.id == selectedCategoryId }
        ?: activeCategories.firstOrNull()

    val enteredAmount = amountText.toDoubleOrNull() ?: 0.0
    val dailyCap = state.dashboard.smartDailyCap
    val dailySafe = dailyCap <= 0.0 || (state.dashboard.todaysExpenses + enteredAmount) <= dailyCap

    fun triggerSave() {
        val amt = amountText.toDoubleOrNull() ?: 0.0
        if (amt <= 0.0) {
            validationError = "Please enter a valid amount greater than zero."
            return
        }
        if (txType == TransactionType.TRANSFER) {
            if (selectedToAccountId == null || selectedToAccountId == selectedAccountId) {
                validationError = "Please select a different destination account for the transfer."
                return
            }
        }
        val finalTitle = titleText.trim().ifEmpty {
            when (txType) {
                TransactionType.TRANSFER -> {
                    val fromName = state.accountMap[selectedAccountId]?.name ?: "Account"
                    val toName = selectedToAccountId?.let { state.accountMap[it]?.name } ?: "Account"
                    "Transfer: $fromName → $toName"
                }
                else -> sourceText.trim().ifEmpty { selectedCategory?.name ?: txType.label }
            }
        }

        val tx = TransactionEntity(
            id = editingTransaction?.id ?: 0L,
            title = finalTitle,
            amount = amt,
            type = txType.name,
            dateMillis = selectedDateMillis,
            categoryId = if (txType == TransactionType.TRANSFER) null else selectedCategory?.id,
            subcategory = if (txType == TransactionType.TRANSFER) "" else selectedSubcategory,
            accountId = selectedAccountId,
            toAccountId = if (txType == TransactionType.TRANSFER) selectedToAccountId else null,
            paymentMethod = selectedPaymentMethod.name,
            source = sourceText.trim(),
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

        val recurringRule = if (isRecurring && txType != TransactionType.TRANSFER && editingTransaction == null) {
            RecurringRuleEntity(
                title = finalTitle,
                amount = amt,
                type = txType.name,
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
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Top Brand Header matching Screenshots 2, 3, 4
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .clickable { onClose() }
                            .testTag("add_tx_back_button"),
                        shape = CircleShape,
                        color = tokens.pill
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = stringResource(R.string.cd_back),
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    RupeeFlowBrandMark(
                        appTitle = if (editingTransaction != null) "Edit Entry" else "Add ${txType.label}",
                        subtitle = state.settings.appTitle
                    )
                }

                Surface(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .clickable { onOpenSettings() },
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.Person,
                            contentDescription = stringResource(R.string.cd_settings),
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        // Sheet Title Row matching Screenshots 2, 3, 4 ("● Add New Expense" + X close button)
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
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(tokens.mintChipBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Text(
                        text = when {
                            editingTransaction != null -> "Edit ${txType.label}"
                            txType == TransactionType.EXPENSE -> stringResource(R.string.add_new_expense)
                            txType == TransactionType.INCOME -> stringResource(R.string.add_new_income)
                            else -> stringResource(R.string.add_new_transfer)
                        },
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }

                Surface(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .clickable { onClose() }
                        .testTag("add_tx_close_button"),
                    shape = CircleShape,
                    color = tokens.pill
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = stringResource(R.string.cd_close),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        // Transaction Type Selector Pills (Expense / Income / Transfer)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TransactionType.entries.forEach { typeOption ->
                    val selected = txType == typeOption
                    FilterChip(
                        selected = selected,
                        onClick = {
                            txType = typeOption
                            selectedCategoryId = state.categories.firstOrNull { it.type == typeOption.name }?.id
                            selectedSubcategory = ""
                            if (typeOption == TransactionType.TRANSFER) {
                                captureMode = "manual"
                            }
                        },
                        label = { Text(typeOption.label) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("tx_type_${typeOption.name.lowercase()}")
                    )
                }
            }
        }

        // 3-Way Segmented Pill Control (EXACT match to Screenshots 2, 3, 4: Manual | Voice AI | AI Scan)
        if (txType != TransactionType.TRANSFER) {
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
        }

        // Validation Error Banner
        if (validationError != null) {
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = tokens.negativeSoft,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = validationError!!,
                        style = MaterialTheme.typography.bodyMedium,
                        color = tokens.negative,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
        }

        // Mode-Specific Body
        when (captureMode) {
            "voice" -> {
                item {
                    VoiceAiCaptureSection(
                        state = state,
                        onApplyParsed = { parsed ->
                            txType = parsed.type
                            if (parsed.amount > 0.0) {
                                amountText = if (parsed.amount % 1.0 == 0.0) {
                                    parsed.amount.toLong().toString()
                                } else {
                                    parsed.amount.toString()
                                }
                            }
                            titleText = parsed.title
                            selectedCategoryId = parsed.matchedCategoryId
                            selectedPaymentMethod = parsed.paymentMethod
                            validationError = null
                            captureMode = "manual"
                        },
                        onQuickSaveParsed = { parsed ->
                            val fallbackCat = parsed.matchedCategoryId
                                ?: state.categories.firstOrNull { it.type == parsed.type.name }?.id
                            val tx = TransactionEntity(
                                title = parsed.title,
                                amount = parsed.amount,
                                type = parsed.type.name,
                                dateMillis = System.currentTimeMillis(),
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
                            txType = TransactionType.EXPENSE
                            titleText = scanned.merchantName
                            sourceText = scanned.merchantName
                            if (scanned.totalAmount > 0.0) {
                                amountText = scanned.totalAmount.toString()
                            }
                            if (scanned.taxAmount > 0.0) {
                                taxText = scanned.taxAmount.toString()
                            }
                            selectedDateMillis = scanned.dateMillis
                            selectedPaymentMethod = scanned.paymentMethod
                            selectedCategoryId = scanned.suggestedCategoryId
                            if (scanned.recognizedItems.isNotEmpty()) {
                                notesText = "Items: ${scanned.recognizedItems.joinToString(", ")}"
                            }
                            receiptUri = uriStr
                            receiptMime = mime
                            validationError = null
                            captureMode = "manual"
                        },
                        onSaveScannedDirectly = { scanned, uriStr, mime ->
                            val tx = TransactionEntity(
                                title = scanned.merchantName,
                                amount = scanned.totalAmount,
                                type = TransactionType.EXPENSE.name,
                                dateMillis = scanned.dateMillis,
                                categoryId = scanned.suggestedCategoryId,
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
                        }
                    )
                }
            }

            else -> {
                // MANUAL MODE (EXACT visual design of Screenshot 3!)
                // 1. Enter Amount Card with Daily Budget Safe pill & +₹50/+₹100/+₹500/+₹1,000 chips
                item {
                    RupeeFlowCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "ENTER AMOUNT",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    letterSpacing = 0.8.sp
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (txType == TransactionType.EXPENSE) {
                                Surface(
                                    shape = CircleShape,
                                    color = if (dailySafe) tokens.mintSoftSurface else tokens.negativeSoft
                                ) {
                                    Text(
                                        text = if (dailySafe) "Daily Budget Safe" else "Above Daily Cap",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = if (dailySafe) tokens.positive else tokens.negative,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = currency.symbol,
                                style = MaterialTheme.typography.headlineLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            BasicTextField(
                                value = amountText,
                                onValueChange = { raw ->
                                    val filtered = raw.filter { it.isDigit() || it == '.' }
                                    if (filtered.count { it == '.' } <= 1) {
                                        amountText = filtered
                                        validationError = null
                                    }
                                },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                textStyle = MaterialTheme.typography.displayLarge.copy(
                                    color = MaterialTheme.colorScheme.onSurface,
                                    textAlign = TextAlign.Center
                                ),
                                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                decorationBox = { inner ->
                                    Box(
                                        modifier = Modifier.defaultMinSize(minWidth = 100.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (amountText.isEmpty()) {
                                            Text(
                                                text = "0",
                                                style = MaterialTheme.typography.displayLarge,
                                                color = tokens.mutedText
                                            )
                                        }
                                        inner()
                                    }
                                },
                                modifier = Modifier.testTag("amount_input")
                            )
                        }

                        Spacer(modifier = Modifier.height(18.dp))

                        // Quick Increment Chips (+₹50, +₹100, +₹500, +₹1,000) matching Screenshot 3
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(50, 100, 500, 1000).forEach { delta ->
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 40.dp)
                                        .clip(CircleShape)
                                        .clickable {
                                            val current = amountText.toDoubleOrNull() ?: 0.0
                                            val next = current + delta
                                            amountText = if (next % 1.0 == 0.0) next.toLong().toString() else next.toString()
                                            validationError = null
                                        }
                                        .testTag("quick_add_$delta"),
                                    shape = CircleShape,
                                    color = tokens.pill
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(vertical = 9.dp)
                                    ) {
                                        Text(
                                            text = "+${currency.symbol}${if (delta == 1000) "1,000" else delta}",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 2. Select Category 3-Column Grid (EXACT visual design of Screenshot 3!)
                if (txType != TransactionType.TRANSFER) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Select Category",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Text(
                                        text = "+ Custom",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier
                                            .clickable { showCustomCategoryDialog = true }
                                            .padding(4.dp)
                                            .testTag("add_custom_category_button")
                                    )
                                    Text(
                                        text = if (showAllCategories) "Show Less" else "All (${activeCategories.size})",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier
                                            .clickable { showAllCategories = !showAllCategories }
                                            .padding(4.dp)
                                    )
                                }
                            }

                            val displayedCats = if (showAllCategories) activeCategories else activeCategories.take(6)
                            displayedCats.chunked(3).forEach { rowItems ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    rowItems.forEach { cat ->
                                        val isSelected = cat.id == selectedCategory?.id
                                        CategoryGridTile(
                                            category = cat,
                                            isSelected = isSelected,
                                            onClick = {
                                                selectedCategoryId = cat.id
                                                selectedSubcategory = ""
                                            },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    repeat(3 - rowItems.size) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }

                            // Subcategories chips if selected category has subcategories
                            val subcats = selectedCategory?.subcategoryList().orEmpty()
                            if (subcats.isNotEmpty()) {
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(subcats) { sub ->
                                        FilterChip(
                                            selected = selectedSubcategory == sub,
                                            onClick = {
                                                selectedSubcategory = if (selectedSubcategory == sub) "" else sub
                                            },
                                            label = { Text(sub) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 3. Payment Mode Section (EXACT visual design of Screenshot 3: UPI ✓ | Cash | Card ...)
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Payment Mode",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = "Instant UPI Sync Active",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(PaymentMethod.entries) { method ->
                                val selected = selectedPaymentMethod == method
                                Surface(
                                    modifier = Modifier
                                        .defaultMinSize(minHeight = 46.dp)
                                        .clip(CircleShape)
                                        .clickable { selectedPaymentMethod = method }
                                        .testTag("payment_mode_${method.name.lowercase()}"),
                                    shape = CircleShape,
                                    color = if (selected) MaterialTheme.colorScheme.primary else tokens.card,
                                    border = BorderStroke(
                                        1.dp,
                                        if (selected) MaterialTheme.colorScheme.primary else tokens.border
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 11.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                                    ) {
                                        Icon(
                                            imageVector = paymentMethodIconFor(method),
                                            contentDescription = null,
                                            tint = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = method.shortLabel,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                        )
                                        if (selected) {
                                            Icon(
                                                imageVector = Icons.Filled.Check,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onPrimary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 4. Account Selector (From / To Account for Transfers)
                item {
                    AccountSelectorCard(
                        state = state,
                        isTransfer = txType == TransactionType.TRANSFER,
                        selectedAccountId = selectedAccountId,
                        selectedToAccountId = selectedToAccountId,
                        onSelectAccount = { selectedAccountId = it },
                        onSelectToAccount = { selectedToAccountId = it }
                    )
                }

                // 5. Date & Time Row (matches Screenshot 3 bottom card)
                item {
                    RupeeFlowCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showDatePicker = true },
                        cornerRadius = 18.dp,
                        contentPadding = 14.dp
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(tokens.pill),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.CalendarMonth,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Column {
                                    Text(
                                        text = "Date & Time",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = DateUtils.formatDateTime(selectedDateMillis, state.settings.dateFormat.pattern),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                            Surface(
                                shape = CircleShape,
                                color = tokens.pill,
                                modifier = Modifier.size(36.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.Edit,
                                        contentDescription = "Edit date",
                                        tint = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // 6. Full Transaction Details (Title, Source, Notes, Tags, Ref #, Tax, Attachment, Recurring)
                item {
                    RupeeFlowCard(modifier = Modifier.fillMaxWidth()) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(
                                text = "Transaction Details",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            OutlinedTextField(
                                value = titleText,
                                onValueChange = { titleText = it },
                                label = { Text(if (txType == TransactionType.INCOME) "Income Title" else "Title / Merchant") },
                                placeholder = { Text("e.g., Lunch, Metro Card, Monthly Salary") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("title_input")
                            )

                            if (txType == TransactionType.INCOME) {
                                OutlinedTextField(
                                    value = sourceText,
                                    onValueChange = { sourceText = it },
                                    label = { Text("Income Source / Payer") },
                                    placeholder = { Text("e.g., Employer, Client, Tenant") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }

                            OutlinedTextField(
                                value = notesText,
                                onValueChange = { notesText = it },
                                label = { Text("Description / Notes") },
                                minLines = 2,
                                maxLines = 3,
                                modifier = Modifier.fillMaxWidth()
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedTextField(
                                    value = tagsText,
                                    onValueChange = { tagsText = it },
                                    label = { Text("Tags") },
                                    placeholder = { Text("work, reimbursable") },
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

                            if (txType == TransactionType.EXPENSE) {
                                OutlinedTextField(
                                    value = taxText,
                                    onValueChange = { taxText = it.filter { c -> c.isDigit() || c == '.' } },
                                    label = { Text("Tax / GST Included (Optional)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }

                            // Receipt / Document Attachment (JPG, JPEG, PNG, PDF via zero-permission Photo Picker & SAF)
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
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Filled.AttachFile, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Attach Photo")
                                }
                                OutlinedButton(
                                    onClick = { pdfPicker.launch(arrayOf("application/pdf", "image/*")) },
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
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Attachment linked (${if (receiptMime.contains("pdf")) "PDF" else "Image"})",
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

                            // Recurring option for new Expense or Income
                            if (editingTransaction == null && txType != TransactionType.TRANSFER) {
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
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                        Column {
                                            Text("Make Recurring", style = MaterialTheme.typography.titleSmall)
                                            Text(
                                                "Auto-schedule without duplicates",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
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

                // 7. Primary Emerald Save Button
                item {
                    Button(
                        onClick = { triggerSave() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("save_transaction_button"),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                    ) {
                        Text(
                            text = if (editingTransaction != null) "Update ${txType.label}" else "Save ${txType.label}",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }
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

    if (showCustomCategoryDialog) {
        AddCustomCategoryDialog(
            type = txType.name,
            onSave = { cat ->
                onAddCustomCategory(cat)
                showCustomCategoryDialog = false
            },
            onDismiss = { showCustomCategoryDialog = false }
        )
    }
}

@Composable
private fun CategoryGridTile(
    category: CategoryEntity,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = RupeeFlowThemeTokens.colors
    Surface(
        modifier = modifier
            .height(106.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable { onClick() }
            .testTag("category_tile_${category.id}"),
        shape = RoundedCornerShape(18.dp),
        color = if (isSelected) tokens.mintSoftSurface else tokens.card,
        border = BorderStroke(
            width = if (isSelected) 1.5.dp else 1.dp,
            color = if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f) else tokens.border.copy(alpha = 0.55f)
        )
    ) {
        Box(modifier = Modifier.fillMaxSize().padding(10.dp)) {
            if (isSelected) {
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary)
                        .align(Alignment.TopEnd),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = "Selected",
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(13.dp)
                    )
                }
            }

            Column(
                modifier = Modifier.align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(if (isSelected) tokens.mintAccent else tokens.pill),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = categoryIconFor(category.iconName),
                        contentDescription = category.name,
                        tint = if (isSelected) Color(0xFF003D23) else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Text(
                    text = category.name,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun AccountSelectorCard(
    state: RupeeFlowUiState,
    isTransfer: Boolean,
    selectedAccountId: Long,
    selectedToAccountId: Long?,
    onSelectAccount: (Long) -> Unit,
    onSelectToAccount: (Long) -> Unit
) {
    val tokens = RupeeFlowThemeTokens.colors
    val currency = state.settings.currency
    var expandFrom by remember { mutableStateOf(false) }
    var expandTo by remember { mutableStateOf(false) }

    val fromAcc = state.accounts.firstOrNull { it.account.id == selectedAccountId }
    val toAcc = state.accounts.firstOrNull { it.account.id == selectedToAccountId }

    RupeeFlowCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 18.dp, contentPadding = 14.dp) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Box {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(tokens.pill)
                        .clickable { expandFrom = true }
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = if (isTransfer) "From Account" else "Payment Account",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = fromAcc?.let {
                                "${it.account.name} (${CurrencyFormatter.format(it.currentBalance, currency)})"
                            } ?: "Select Account",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                }
                DropdownMenu(expanded = expandFrom, onDismissRequest = { expandFrom = false }) {
                    state.accounts.forEach { acc ->
                        DropdownMenuItem(
                            text = {
                                Text("${acc.account.name} • ${CurrencyFormatter.format(acc.currentBalance, currency)}")
                            },
                            onClick = {
                                onSelectAccount(acc.account.id)
                                expandFrom = false
                            }
                        )
                    }
                }
            }

            if (isTransfer) {
                Box {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(tokens.mintSoftSurface)
                            .clickable { expandTo = true }
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "To Account",
                                style = MaterialTheme.typography.labelMedium,
                                color = tokens.positive
                            )
                            Text(
                                text = toAcc?.let {
                                    "${it.account.name} (${CurrencyFormatter.format(it.currentBalance, currency)})"
                                } ?: "Select Destination Account",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Icon(Icons.Filled.SwapHoriz, contentDescription = null, tint = tokens.positive)
                    }
                    DropdownMenu(expanded = expandTo, onDismissRequest = { expandTo = false }) {
                        state.accounts.filter { it.account.id != selectedAccountId }.forEach { acc ->
                            DropdownMenuItem(
                                text = {
                                    Text("${acc.account.name} • ${CurrencyFormatter.format(acc.currentBalance, currency)}")
                                },
                                onClick = {
                                    onSelectToAccount(acc.account.id)
                                    expandTo = false
                                }
                            )
                        }
                    }
                }
            }
        }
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
    var subcats by remember { mutableStateOf(existing?.subcategoriesCsv ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "New Custom Category" else "Edit Category") },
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
                    value = subcats,
                    onValueChange = { subcats = it },
                    label = { Text("Subcategories (comma-separated)") },
                    placeholder = { Text("e.g., Coffee, Snacks, Delivery") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isNotBlank()) {
                        onSave(
                            existing?.copy(name = name.trim(), subcategoriesCsv = subcats.trim())
                                ?: CategoryEntity(
                                    name = name.trim(),
                                    type = type,
                                    subcategoriesCsv = subcats.trim(),
                                    iconName = "Category",
                                    colorHex = 0xFF006B3E,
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
