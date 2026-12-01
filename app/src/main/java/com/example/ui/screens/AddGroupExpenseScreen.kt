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
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.local.GroupExpenseEntity
import com.example.data.local.GroupExpenseSplitEntity
import com.example.data.local.GroupMemberEntity
import com.example.data.local.UdharContactEntity
import com.example.data.model.CurrencyOption
import com.example.data.model.GroupSplitMethod
import com.example.ui.components.RupeeFlowCard
import com.example.ui.components.RupeeFlowDatePickerDialog
import com.example.ui.theme.RupeeFlowThemeTokens
import com.example.util.CurrencyFormatter
import com.example.util.DateUtils
import com.example.util.GroupExpenseWithSplits
import com.example.util.GroupSummary
import com.example.util.UdharAndGroupCalculator
import kotlin.math.abs

/**
 * Full-screen dedicated Add / Edit Group Expense screen with Advanced 3-Mode Bill Split System:
 * - Equal Split (automatic penny-accurate rounding)
 * - Manual Amount Split (₹) with live allocated total, remaining balance & ₹0 participant support
 * - Percentage Split (%) with decimal support (e.g. 12.5%), live rupee preview & 100% validation
 * Preserves manually entered distributions when switching between split modes.
 */
@Composable
fun AddGroupExpenseScreen(
    summary: GroupSummary,
    categories: List<String>,
    existingContacts: List<UdharContactEntity>,
    existing: GroupExpenseWithSplits?,
    currency: CurrencyOption,
    datePattern: String,
    onAddMember: (GroupMemberEntity) -> Unit,
    onSave: (GroupExpenseEntity, List<GroupExpenseSplitEntity>) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onClose() }

    val tokens = RupeeFlowThemeTokens.colors
    val members = summary.members

    var amountText by remember(existing?.expense?.id) {
        mutableStateOf(
            existing?.expense?.amount?.let {
                if (it % 1.0 == 0.0) it.toLong().toString() else it.toString()
            } ?: ""
        )
    }
    var noteTitle by remember(existing?.expense?.id) {
        mutableStateOf(existing?.expense?.title ?: "")
    }
    var dateMillis by remember(existing?.expense?.id) {
        mutableLongStateOf(existing?.expense?.dateMillis ?: System.currentTimeMillis())
    }
    var categoryName by remember(existing?.expense?.id) {
        mutableStateOf(
            existing?.expense?.categoryName
                ?: categories.firstOrNull()
                ?: "Food & Dining"
        )
    }
    var receiptUri by remember(existing?.expense?.id) {
        mutableStateOf(existing?.expense?.receiptUri ?: "")
    }
    var paidByMemberId by remember(existing?.expense?.id, members) {
        mutableLongStateOf(
            existing?.expense?.paidByMemberId
                ?: members.firstOrNull { it.isCurrentUser }?.id
                ?: members.firstOrNull()?.id
                ?: 0L
        )
    }
    var splitMethod by remember(existing?.expense?.id) {
        mutableStateOf(
            existing?.expense?.let { e ->
                GroupSplitMethod.entries.firstOrNull { it.name == e.splitMethod }
            } ?: GroupSplitMethod.EQUAL
        )
    }

    var selectedMemberIds by remember(existing?.expense?.id) {
        mutableStateOf(
            existing?.splits?.map { it.memberId }?.toSet()?.takeIf { it.isNotEmpty() }
                ?: members.map { it.id }.toSet()
        )
    }

    // Automatically include newly added members when user adds people inline
    LaunchedEffect(members.size) {
        val currentIds = members.map { it.id }.toSet()
        if (selectedMemberIds.isEmpty()) {
            selectedMemberIds = currentIds
        } else {
            val added = currentIds - selectedMemberIds
            if (added.isNotEmpty() && existing == null) {
                selectedMemberIds = selectedMemberIds + added
            }
        }
        if (paidByMemberId !in currentIds && members.isNotEmpty()) {
            paidByMemberId = members.firstOrNull { it.isCurrentUser }?.id ?: members.first().id
        }
    }

    // Separate preserved maps so switching split modes NEVER silently overwrites user's manual entries
    val customAmounts = remember(existing?.expense?.id) {
        mutableStateMapOf<Long, String>().apply {
            existing?.splits?.forEach { sp ->
                if (existing.expense.splitMethod == GroupSplitMethod.CUSTOM.name) {
                    put(
                        sp.memberId,
                        if (sp.shareAmount % 1.0 == 0.0) sp.shareAmount.toLong().toString() else sp.shareAmount.toString()
                    )
                }
            }
        }
    }
    val customPercentages = remember(existing?.expense?.id) {
        mutableStateMapOf<Long, String>().apply {
            existing?.splits?.forEach { sp ->
                if (existing.expense.splitMethod == GroupSplitMethod.PERCENTAGE.name) {
                    put(
                        sp.memberId,
                        if (sp.percentage % 1.0 == 0.0) sp.percentage.toLong().toString() else sp.percentage.toString()
                    )
                }
            }
        }
    }

    var showDatePicker by remember { mutableStateOf(false) }
    var showAddMemberDialog by remember { mutableStateOf(false) }

    val imagePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) receiptUri = uri.toString()
    }

    val totalAmount = amountText.toDoubleOrNull() ?: 0.0
    val activeMembers = members.filter { it.id in selectedMemberIds }

    val equalPreview = remember(totalAmount, activeMembers) {
        UdharAndGroupCalculator.computeEqualSplits(totalAmount, activeMembers.map { it.id }).toMap()
    }
    val customAllocated = activeMembers.sumOf { customAmounts[it.id]?.toDoubleOrNull() ?: 0.0 }
    val customRemaining = UdharAndGroupCalculator.round2(totalAmount - customAllocated)

    val percentTotal = UdharAndGroupCalculator.round2(
        activeMembers.sumOf { customPercentages[it.id]?.toDoubleOrNull() ?: 0.0 }
    )
    val percentRemaining = UdharAndGroupCalculator.round2(100.0 - percentTotal)
    val percentagePreview = remember(totalAmount, activeMembers, customPercentages.toMap()) {
        val pairs = activeMembers.map { m -> m.id to (customPercentages[m.id]?.toDoubleOrNull() ?: 0.0) }
        UdharAndGroupCalculator.computePercentageSplits(totalAmount, pairs).associate { it.first to it.second }
    }

    val splitValid = when {
        totalAmount <= 0.0 || activeMembers.isEmpty() || paidByMemberId == 0L -> false
        splitMethod == GroupSplitMethod.EQUAL -> true
        splitMethod == GroupSplitMethod.CUSTOM -> abs(customRemaining) <= 0.01
        splitMethod == GroupSplitMethod.PERCENTAGE -> abs(percentRemaining) <= 0.05
        else -> false
    }

    val paidByName = members.firstOrNull { it.id == paidByMemberId }?.name ?: "Member"

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(tokens.canvas)
    ) {
        // Clean Top Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                Surface(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .clickable { onClose() }
                        .testTag("add_group_expense_back"),
                    shape = CircleShape,
                    color = tokens.card,
                    border = BorderStroke(1.dp, tokens.border)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
                Column {
                    Text(
                        text = if (existing == null) "Add Expense" else "Edit Group Expense",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = summary.group.name,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            TextButton(
                onClick = { showAddMemberDialog = true },
                modifier = Modifier.testTag("group_expense_add_people_top")
            ) {
                Icon(Icons.Filled.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("Add People")
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Prominent Amount Input Card
            item {
                RupeeFlowCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 24.dp, contentPadding = 18.dp) {
                    Text(
                        text = "EXPENSE AMOUNT",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.8.sp
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = currency.symbol,
                            style = MaterialTheme.typography.displayMedium.copy(
                                fontSize = 36.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.width(8.dp))
                        BasicTextField(
                            value = amountText,
                            onValueChange = { raw ->
                                val filtered = raw.filter { it.isDigit() || it == '.' }
                                if (filtered.count { it == '.' } <= 1) amountText = filtered
                            },
                            textStyle = MaterialTheme.typography.displayMedium.copy(
                                fontSize = 38.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSurface
                            ),
                            singleLine = true,
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            decorationBox = { inner ->
                                Box(modifier = Modifier.fillMaxWidth()) {
                                    if (amountText.isEmpty()) {
                                        Text(
                                            text = "0",
                                            style = MaterialTheme.typography.displayMedium.copy(
                                                fontSize = 38.sp,
                                                fontWeight = FontWeight.ExtraBold
                                            ),
                                            color = tokens.mutedText.copy(alpha = 0.45f)
                                        )
                                    }
                                    inner()
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("group_expense_amount_input")
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(50, 100, 500, 1000).forEach { delta ->
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(CircleShape)
                                    .clickable {
                                        val next = (amountText.toDoubleOrNull() ?: 0.0) + delta
                                        amountText = if (next % 1.0 == 0.0) next.toLong().toString() else next.toString()
                                    },
                                shape = CircleShape,
                                color = tokens.pill
                            ) {
                                Box(
                                    modifier = Modifier.padding(vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "+${currency.symbol}$delta",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 2. Note (Optional) + Date + Photo + Category
            item {
                RupeeFlowCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 22.dp, contentPadding = 16.dp) {
                    OutlinedTextField(
                        value = noteTitle,
                        onValueChange = { noteTitle = it },
                        label = { Text("Note / Description (Optional)") },
                        placeholder = { Text("e.g., Hotel booking, Dinner, Cab, Snacks") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("group_expense_title_input")
                    )

                    Spacer(Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { showDatePicker = true }
                                .testTag("group_expense_date_button"),
                            shape = RoundedCornerShape(14.dp),
                            color = tokens.pill
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CalendarMonth,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = DateUtils.formatDate(dateMillis, datePattern),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }

                        OutlinedButton(
                            onClick = {
                                imagePicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("group_expense_photo_button")
                        ) {
                            Icon(Icons.Filled.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (receiptUri.isBlank()) "Add Photo" else "Change Photo")
                        }
                    }

                    if (receiptUri.isNotBlank()) {
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(tokens.pill)
                                .padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                AsyncImage(
                                    model = receiptUri,
                                    contentDescription = "Receipt photo",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                )
                                Text(
                                    text = "Bill photo attached",
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            IconButton(onClick = { receiptUri = "" }) {
                                Icon(Icons.Filled.Close, contentDescription = "Remove photo")
                            }
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = "Category",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(6.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(categories.ifEmpty { listOf("Food & Dining", "Travel", "Groceries", "Hotel", "Shopping", "Other") }) { cat ->
                            FilterChip(
                                selected = categoryName == cat,
                                onClick = { categoryName = cat },
                                label = { Text(cat) }
                            )
                        }
                    }
                }
            }

            // 3. Paid By Section
            item {
                RupeeFlowCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 22.dp, contentPadding = 16.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Paid By",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "$paidByName paid ${CurrencyFormatter.format(totalAmount, currency)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(members, key = { it.id }) { member ->
                            val isPayer = paidByMemberId == member.id
                            FilterChip(
                                selected = isPayer,
                                onClick = { paidByMemberId = member.id },
                                leadingIcon = if (isPayer) {
                                    { Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                } else null,
                                label = { Text(member.name) }
                            )
                        }
                    }
                }
            }

            // 4. Advanced 3-Mode Split Section (Equal | Amount (₹) | Percentage (%))
            item {
                RupeeFlowCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 22.dp, contentPadding = 16.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Split Between (${activeMembers.size}/${members.size})",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Select participants & split mode",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        TextButton(onClick = { showAddMemberDialog = true }) {
                            Icon(Icons.Filled.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Add")
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    // Clean 3-Way Segmented Selector: Equal | Amount (₹) | Percentage (%)
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = tokens.pill,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            listOf(
                                Triple(GroupSplitMethod.EQUAL, "Equal", "split_mode_equal"),
                                Triple(GroupSplitMethod.CUSTOM, "Amount (${currency.symbol})", "split_mode_amount"),
                                Triple(GroupSplitMethod.PERCENTAGE, "Percent (%)", "split_mode_percent")
                            ).forEach { (mode, label, tag) ->
                                val selected = splitMethod == mode
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 42.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { splitMethod = mode }
                                        .testTag(tag),
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (selected) MaterialTheme.colorScheme.primary else tokens.pill
                                ) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 8.dp)) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Live Validation / Summary Strip for Manual Amount & Percentage Modes
                    if (splitMethod == GroupSplitMethod.CUSTOM) {
                        Spacer(Modifier.height(10.dp))
                        val isBalanced = abs(customRemaining) <= 0.01 && totalAmount > 0.0
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isBalanced) tokens.mintSoftSurface else tokens.negativeSoft,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 9.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Allocated: ${CurrencyFormatter.format(customAllocated, currency)}",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (isBalanced) tokens.positive else tokens.negative
                                )
                                Text(
                                    text = when {
                                        isBalanced -> "Matched ✓"
                                        customRemaining > 0 -> "Remaining: ${CurrencyFormatter.format(customRemaining, currency)}"
                                        else -> "Over by ${CurrencyFormatter.format(abs(customRemaining), currency)}"
                                    },
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (isBalanced) tokens.positive else tokens.negative
                                )
                            }
                        }
                    } else if (splitMethod == GroupSplitMethod.PERCENTAGE) {
                        Spacer(Modifier.height(10.dp))
                        val isBalanced = abs(percentRemaining) <= 0.05 && totalAmount > 0.0
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isBalanced) tokens.mintSoftSurface else tokens.negativeSoft,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 9.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    if (!isBalanced) {
                                        Icon(
                                            Icons.Filled.Warning,
                                            contentDescription = null,
                                            tint = tokens.negative,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                    Text(
                                        text = "Total: ${percentTotal}% / 100%",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = if (isBalanced) tokens.positive else tokens.negative
                                    )
                                }
                                Text(
                                    text = when {
                                        isBalanced -> "Valid 100% ✓"
                                        percentRemaining > 0 -> "${percentRemaining}% left"
                                        else -> "${abs(percentRemaining)}% over"
                                    },
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (isBalanced) tokens.positive else tokens.negative
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    // Individual Member Rows with Participation Toggle, Share & Live Owes/Gets Preview
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        members.forEach { member ->
                            val included = member.id in selectedMemberIds
                            val memberShare = when {
                                !included -> 0.0
                                splitMethod == GroupSplitMethod.EQUAL -> equalPreview[member.id] ?: 0.0
                                splitMethod == GroupSplitMethod.CUSTOM -> customAmounts[member.id]?.toDoubleOrNull() ?: 0.0
                                splitMethod == GroupSplitMethod.PERCENTAGE -> percentagePreview[member.id] ?: 0.0
                                else -> 0.0
                            }
                            val paidByThis = if (member.id == paidByMemberId) totalAmount else 0.0
                            val memberNet = UdharAndGroupCalculator.round2(paidByThis - memberShare)

                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = if (included) tokens.pill else tokens.canvas,
                                border = BorderStroke(
                                    1.dp,
                                    if (included) tokens.border else tokens.border.copy(alpha = 0.45f)
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Checkbox(
                                                checked = included,
                                                onCheckedChange = { checked ->
                                                    if (checked) {
                                                        selectedMemberIds = selectedMemberIds + member.id
                                                    } else if (selectedMemberIds.size > 1) {
                                                        selectedMemberIds = selectedMemberIds - member.id
                                                    }
                                                }
                                            )
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = if (member.id == paidByMemberId) "${member.name} (Payer)" else member.name,
                                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                if (totalAmount > 0.0) {
                                                    val statusLabel = when {
                                                        memberNet > 0.005 -> "Gets back ${CurrencyFormatter.format(memberNet, currency)}"
                                                        memberNet < -0.005 -> "Owes ${CurrencyFormatter.format(abs(memberNet), currency)}"
                                                        else -> "Settled (₹0)"
                                                    }
                                                    val statusColor = when {
                                                        memberNet > 0.005 -> tokens.positive
                                                        memberNet < -0.005 -> tokens.negative
                                                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                                                    }
                                                    Text(
                                                        text = statusLabel,
                                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                                        color = statusColor
                                                    )
                                                }
                                            }
                                        }

                                        if (included) {
                                            when (splitMethod) {
                                                GroupSplitMethod.EQUAL -> {
                                                    Text(
                                                        text = CurrencyFormatter.format(memberShare, currency),
                                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                                        color = MaterialTheme.colorScheme.primary,
                                                        modifier = Modifier.padding(end = 6.dp)
                                                    )
                                                }

                                                GroupSplitMethod.CUSTOM -> {
                                                    OutlinedTextField(
                                                        value = customAmounts[member.id] ?: "",
                                                        onValueChange = { raw ->
                                                            val f = raw.filter { it.isDigit() || it == '.' }
                                                            if (f.count { it == '.' } <= 1) customAmounts[member.id] = f
                                                        },
                                                        placeholder = { Text("0") },
                                                        prefix = { Text(currency.symbol) },
                                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                                        singleLine = true,
                                                        shape = RoundedCornerShape(12.dp),
                                                        modifier = Modifier
                                                            .width(118.dp)
                                                            .testTag("custom_split_input_${member.id}")
                                                    )
                                                }

                                                GroupSplitMethod.PERCENTAGE -> {
                                                    Column(horizontalAlignment = Alignment.End) {
                                                        OutlinedTextField(
                                                            value = customPercentages[member.id] ?: "",
                                                            onValueChange = { raw ->
                                                                val f = raw.filter { it.isDigit() || it == '.' }
                                                                if (f.count { it == '.' } <= 1) customPercentages[member.id] = f
                                                            },
                                                            placeholder = { Text("0") },
                                                            suffix = { Text("%") },
                                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                                            singleLine = true,
                                                            shape = RoundedCornerShape(12.dp),
                                                            modifier = Modifier
                                                                .width(106.dp)
                                                                .testTag("percent_split_input_${member.id}")
                                                        )
                                                        Text(
                                                            text = CurrencyFormatter.format(memberShare, currency),
                                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                                            color = MaterialTheme.colorScheme.primary
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Fixed Bottom Save Bar
        Surface(
            color = tokens.card,
            shadowElevation = 8.dp,
            border = BorderStroke(1.dp, tokens.border.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Button(
                onClick = {
                    val computedSplits: List<GroupExpenseSplitEntity> = when (splitMethod) {
                        GroupSplitMethod.EQUAL -> {
                            val pct = if (activeMembers.isNotEmpty()) {
                                UdharAndGroupCalculator.round2(100.0 / activeMembers.size)
                            } else 0.0
                            UdharAndGroupCalculator.computeEqualSplits(totalAmount, activeMembers.map { it.id })
                                .map { (mId, share) ->
                                    GroupExpenseSplitEntity(
                                        expenseId = existing?.expense?.id ?: 0L,
                                        memberId = mId,
                                        shareAmount = share,
                                        percentage = pct
                                    )
                                }
                        }

                        GroupSplitMethod.CUSTOM -> {
                            activeMembers.map { m ->
                                val share = UdharAndGroupCalculator.round2(customAmounts[m.id]?.toDoubleOrNull() ?: 0.0)
                                val pct = if (totalAmount > 0.0) UdharAndGroupCalculator.round2((share / totalAmount) * 100.0) else 0.0
                                GroupExpenseSplitEntity(
                                    expenseId = existing?.expense?.id ?: 0L,
                                    memberId = m.id,
                                    shareAmount = share,
                                    percentage = pct
                                )
                            }
                        }

                        GroupSplitMethod.PERCENTAGE -> {
                            val pctPairs = activeMembers.map { m ->
                                m.id to (customPercentages[m.id]?.toDoubleOrNull() ?: 0.0)
                            }
                            UdharAndGroupCalculator.computePercentageSplits(totalAmount, pctPairs)
                                .map { (mId, share, pct) ->
                                    GroupExpenseSplitEntity(
                                        expenseId = existing?.expense?.id ?: 0L,
                                        memberId = mId,
                                        shareAmount = share,
                                        percentage = pct
                                    )
                                }
                        }
                    }

                    val finalTitle = noteTitle.trim().ifEmpty { "$categoryName Split" }
                    val entity = existing?.expense?.copy(
                        title = finalTitle,
                        amount = totalAmount,
                        paidByMemberId = paidByMemberId,
                        categoryName = categoryName,
                        dateMillis = dateMillis,
                        splitMethod = splitMethod.name,
                        receiptUri = receiptUri
                    ) ?: GroupExpenseEntity(
                        groupId = summary.group.id,
                        title = finalTitle,
                        amount = totalAmount,
                        paidByMemberId = paidByMemberId,
                        categoryName = categoryName,
                        dateMillis = dateMillis,
                        splitMethod = splitMethod.name,
                        receiptUri = receiptUri
                    )
                    onSave(entity, computedSplits)
                },
                enabled = splitValid,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .height(54.dp)
                    .testTag("save_group_expense_button")
            ) {
                Text(
                    text = if (existing == null) "Add Expense" else "Update Expense",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            }
        }
    }

    if (showDatePicker) {
        RupeeFlowDatePickerDialog(
            initialMillis = dateMillis,
            onDateSelected = {
                dateMillis = it
                showDatePicker = false
            },
            onDismiss = { showDatePicker = false }
        )
    }

    if (showAddMemberDialog) {
        AddSingleGroupMemberDialog(
            groupId = summary.group.id,
            existingContacts = existingContacts,
            existingMemberNames = members.map { it.name.lowercase() }.toSet(),
            onAdd = { m ->
                onAddMember(m)
                showAddMemberDialog = false
            },
            onDismiss = { showAddMemberDialog = false }
        )
    }
}
