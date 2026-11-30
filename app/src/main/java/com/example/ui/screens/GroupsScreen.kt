package com.example.ui.screens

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
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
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
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.ExpenseGroupEntity
import com.example.data.local.GroupExpenseEntity
import com.example.data.local.GroupExpenseSplitEntity
import com.example.data.local.GroupMemberEntity
import com.example.data.local.UdharContactEntity
import com.example.data.model.CurrencyOption
import com.example.data.model.GroupSplitMethod
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.RupeeFlowCard
import com.example.ui.components.RupeeFlowDatePickerDialog
import com.example.ui.components.categoryIconFor
import com.example.ui.theme.RupeeFlowThemeTokens
import com.example.util.CurrencyFormatter
import com.example.util.DateUtils
import com.example.util.GroupExpenseWithSplits
import com.example.util.GroupSettlementSuggestion
import com.example.util.GroupSummary
import com.example.util.UdharAndGroupCalculator
import com.example.viewmodel.RupeeFlowUiState
import kotlin.math.abs

private val GROUP_ICON_OPTIONS = listOf(
    "Groups", "Flight", "Home", "Restaurant", "Celebration", "Work", "ShoppingBag", "DirectionsTransit"
)

@Composable
fun GroupsContent(
    state: RupeeFlowUiState,
    onOpenGroup: (Long) -> Unit,
    onSaveGroup: (ExpenseGroupEntity, List<GroupMemberEntity>, ((Long) -> Unit)?) -> Unit
) {
    val tokens = RupeeFlowThemeTokens.colors
    val currency = state.settings.currency
    var showCreateGroupDialog by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Shared Expense Groups",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Trips, Roommates, Events & Office lunches",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Button(
                onClick = { showCreateGroupDialog = true },
                shape = CircleShape,
                modifier = Modifier.testTag("create_group_button")
            ) {
                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("New Group")
            }
        }

        if (state.groups.isEmpty()) {
            EmptyStateCard(
                icon = Icons.Filled.Groups,
                title = "No expense groups yet",
                subtitle = "Create a group for a trip, flatmates, or party to split bills equally, by custom amounts, or percentages with automatic settlement.",
                actionLabel = "Create First Group",
                onAction = { showCreateGroupDialog = true }
            )
        } else {
            state.groups.forEach { gs ->
                RupeeFlowCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenGroup(gs.group.id) }
                        .testTag("group_card_${gs.group.id}"),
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
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(tokens.mintSoftSurface),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = categoryIconFor(gs.group.iconName),
                                    contentDescription = gs.group.name,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                            Column {
                                Text(
                                    text = gs.group.name,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${gs.members.size} members • ${gs.expenses.size} entries",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = CurrencyFormatter.format(gs.totalGroupExpense, currency),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Surface(
                                shape = CircleShape,
                                color = if (gs.isFullySettled) tokens.mintChipBg else tokens.warningSoft
                            ) {
                                Text(
                                    text = if (gs.isFullySettled) "Settled" else "${gs.settlements.size} pending",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (gs.isFullySettled) tokens.positive else tokens.warning,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateGroupDialog) {
        CreateEditGroupDialog(
            existingGroup = null,
            existingContacts = state.udharContacts.map { it.contact },
            currentUserName = state.settings.userName.ifBlank { "You" },
            onSave = { grp, members ->
                onSaveGroup(grp, members, null)
                showCreateGroupDialog = false
            },
            onDismiss = { showCreateGroupDialog = false }
        )
    }
}

@Composable
fun GroupDetailScreen(
    summary: GroupSummary,
    state: RupeeFlowUiState,
    onBack: () -> Unit,
    onSaveGroup: (ExpenseGroupEntity, List<GroupMemberEntity>, ((Long) -> Unit)?) -> Unit,
    onAddMember: (GroupMemberEntity) -> Unit,
    onDeleteMember: (Long) -> Unit,
    onDeleteGroup: (Long) -> Unit,
    onSaveExpense: (GroupExpenseEntity, List<GroupExpenseSplitEntity>) -> Unit,
    onDeleteExpense: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    val tokens = RupeeFlowThemeTokens.colors
    val currency = state.settings.currency
    val datePattern = state.settings.dateFormat.pattern

    var showAddExpenseDialog by remember { mutableStateOf(false) }
    var editingExpense by remember { mutableStateOf<GroupExpenseWithSplits?>(null) }
    var deletingExpense by remember { mutableStateOf<GroupExpenseEntity?>(null) }
    var showEditGroupDialog by remember { mutableStateOf(false) }
    var showDeleteGroupConfirm by remember { mutableStateOf(false) }
    var showAddMemberDialog by remember { mutableStateOf(false) }
    var confirmingSettlement by remember { mutableStateOf<GroupSettlementSuggestion?>(null) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(tokens.canvas),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 48.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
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
                            .testTag("group_detail_back_button"),
                        shape = CircleShape,
                        color = tokens.pill
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", modifier = Modifier.size(20.dp))
                        }
                    }
                    Column {
                        Text(
                            text = summary.group.name,
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (summary.group.description.isNotBlank()) {
                            Text(
                                text = summary.group.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                Row {
                    IconButton(onClick = { showEditGroupDialog = true }) {
                        Icon(Icons.Filled.Edit, contentDescription = "Edit group")
                    }
                    IconButton(onClick = { showDeleteGroupConfirm = true }) {
                        Icon(Icons.Filled.Delete, contentDescription = "Delete group", tint = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }

        // Total Expense & Add Group Expense CTA
        item {
            RupeeFlowCard(modifier = Modifier.fillMaxWidth(), contentPadding = 16.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("TOTAL GROUP EXPENSE", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = CurrencyFormatter.format(summary.totalGroupExpense, currency),
                            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Button(
                        onClick = {
                            editingExpense = null
                            showAddExpenseDialog = true
                        },
                        enabled = summary.members.isNotEmpty(),
                        shape = CircleShape,
                        modifier = Modifier.testTag("add_group_expense_button")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Add Expense")
                    }
                }
            }
        }

        // Member Balances Card
        item {
            RupeeFlowCard(modifier = Modifier.fillMaxWidth(), contentPadding = 16.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Member Balances (${summary.members.size})",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                    TextButton(onClick = { showAddMemberDialog = true }) {
                        Icon(Icons.Filled.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Add Member")
                    }
                }
                Spacer(Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    summary.memberBalances.forEach { mb ->
                        val (bg, fg, statusText) = when {
                            mb.netBalance > 0.005 -> Triple(
                                tokens.mintChipBg,
                                tokens.positive,
                                "Gets ${CurrencyFormatter.format(mb.amountToReceive, currency)}"
                            )
                            mb.netBalance < -0.005 -> Triple(
                                tokens.negativeSoft,
                                tokens.negative,
                                "Owes ${CurrencyFormatter.format(mb.amountToPay, currency)}"
                            )
                            else -> Triple(tokens.pill, MaterialTheme.colorScheme.onSurfaceVariant, "Settled")
                        }
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = tokens.pill,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = mb.member.name,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                    )
                                    Text(
                                        text = "Paid ${CurrencyFormatter.format(mb.totalPaid, currency, false)} • Share ${CurrencyFormatter.format(mb.totalShare, currency, false)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Surface(shape = CircleShape, color = bg) {
                                    Text(
                                        text = statusText,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = fg,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Simplified Settlements Card
        item {
            RupeeFlowCard(modifier = Modifier.fillMaxWidth(), contentPadding = 16.dp) {
                Text(
                    text = "Settlement Plan",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
                Spacer(Modifier.height(8.dp))
                if (summary.settlements.isEmpty()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = tokens.positive, modifier = Modifier.size(20.dp))
                        Text(
                            text = "Everyone in this group is completely settled!",
                            style = MaterialTheme.typography.bodyMedium,
                            color = tokens.positive
                        )
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        summary.settlements.forEach { s ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = tokens.mintSoftSurface,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${s.fromMember.name} → ${s.toMember.name}",
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = CurrencyFormatter.format(s.amount, currency),
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                            color = tokens.positive
                                        )
                                    }
                                    Button(
                                        onClick = { confirmingSettlement = s },
                                        shape = CircleShape
                                    ) {
                                        Text("Settle Up")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Group Expenses List
        item {
            Text(
                text = "Group Expenses (${summary.expenses.size})",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        if (summary.expenses.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Filled.ReceiptLong,
                    title = "No group expenses yet",
                    subtitle = "Add a shared bill and split it equally, by custom amounts, or by percentages.",
                    actionLabel = "Add Group Expense",
                    onAction = {
                        editingExpense = null
                        showAddExpenseDialog = true
                    }
                )
            }
        } else {
            items(summary.expenses, key = { it.expense.id }) { item ->
                val exp = item.expense
                val methodLabel = GroupSplitMethod.entries.firstOrNull { it.name == exp.splitMethod }?.label ?: exp.splitMethod
                RupeeFlowCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            if (!exp.isSettlement) {
                                editingExpense = item
                                showAddExpenseDialog = true
                            }
                        },
                    cornerRadius = 16.dp,
                    contentPadding = 12.dp
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = exp.title,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                if (exp.receiptUri.isNotBlank()) {
                                    Icon(Icons.Filled.AttachFile, contentDescription = "Has photo", modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.primary)
                                }
                                if (exp.isSettlement) {
                                    Surface(shape = CircleShape, color = tokens.mintChipBg) {
                                        Text(
                                            "Settlement",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = tokens.positive,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                            Text(
                                text = "Paid by ${item.paidByName} • ${DateUtils.formatDate(exp.dateMillis, datePattern)}" +
                                    if (!exp.isSettlement) " • $methodLabel (${item.splits.size})" else "",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = CurrencyFormatter.format(exp.amount, currency),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (exp.isSettlement) tokens.positive else MaterialTheme.colorScheme.onSurface
                            )
                            Row {
                                if (!exp.isSettlement) {
                                    IconButton(
                                        onClick = {
                                            editingExpense = item
                                            showAddExpenseDialog = true
                                        },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(Icons.Filled.Edit, contentDescription = "Edit expense", modifier = Modifier.size(16.dp))
                                    }
                                }
                                IconButton(
                                    onClick = { deletingExpense = exp },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(Icons.Filled.Delete, contentDescription = "Delete expense", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddExpenseDialog) {
        GroupExpenseEditorDialog(
            groupId = summary.group.id,
            members = summary.members,
            categories = state.expenseCategories.map { it.name },
            existing = editingExpense,
            currency = currency,
            datePattern = datePattern,
            onSave = { exp, splits ->
                onSaveExpense(exp, splits)
                showAddExpenseDialog = false
                editingExpense = null
            },
            onDismiss = {
                showAddExpenseDialog = false
                editingExpense = null
            }
        )
    }

    if (showEditGroupDialog) {
        CreateEditGroupDialog(
            existingGroup = summary.group,
            existingContacts = state.udharContacts.map { it.contact },
            currentUserName = state.settings.userName.ifBlank { "You" },
            onSave = { grp, _ ->
                onSaveGroup(grp, emptyList(), null)
                showEditGroupDialog = false
            },
            onDismiss = { showEditGroupDialog = false }
        )
    }

    if (showAddMemberDialog) {
        AddSingleGroupMemberDialog(
            groupId = summary.group.id,
            existingContacts = state.udharContacts.map { it.contact },
            existingMemberNames = summary.members.map { it.name.lowercase() }.toSet(),
            onAdd = { m ->
                onAddMember(m)
                showAddMemberDialog = false
            },
            onDismiss = { showAddMemberDialog = false }
        )
    }

    confirmingSettlement?.let { s ->
        AlertDialog(
            onDismissRequest = { confirmingSettlement = null },
            title = { Text("Record Group Settlement?") },
            text = {
                Text("Record that ${s.fromMember.name} paid ${CurrencyFormatter.format(s.amount, currency)} to ${s.toMember.name}?")
            },
            confirmButton = {
                Button(onClick = {
                    val settlementExpense = GroupExpenseEntity(
                        groupId = summary.group.id,
                        title = "Settlement: ${s.fromMember.name} → ${s.toMember.name}",
                        amount = s.amount,
                        paidByMemberId = s.fromMember.id,
                        categoryName = "Settlement",
                        dateMillis = System.currentTimeMillis(),
                        splitMethod = GroupSplitMethod.CUSTOM.name,
                        isSettlement = true
                    )
                    val settlementSplit = listOf(
                        GroupExpenseSplitEntity(
                            expenseId = 0L,
                            memberId = s.toMember.id,
                            shareAmount = s.amount,
                            percentage = 100.0
                        )
                    )
                    onSaveExpense(settlementExpense, settlementSplit)
                    confirmingSettlement = null
                }) { Text("Confirm") }
            },
            dismissButton = {
                TextButton(onClick = { confirmingSettlement = null }) { Text("Cancel") }
            }
        )
    }

    deletingExpense?.let { exp ->
        ConfirmDeleteDialog(
            title = "Delete Group Expense?",
            message = "Delete \"${exp.title}\" (${CurrencyFormatter.format(exp.amount, currency)})? All member shares and settlements will recalculate.",
            onConfirm = {
                onDeleteExpense(exp.id)
                deletingExpense = null
            },
            onDismiss = { deletingExpense = null }
        )
    }

    if (showDeleteGroupConfirm) {
        ConfirmDeleteDialog(
            title = "Delete Group \"${summary.group.name}\"?",
            message = "This permanently removes the group, its members, and all ${summary.expenses.size} group expense records.",
            onConfirm = {
                onDeleteGroup(summary.group.id)
                showDeleteGroupConfirm = false
            },
            onDismiss = { showDeleteGroupConfirm = false }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CreateEditGroupDialog(
    existingGroup: ExpenseGroupEntity?,
    existingContacts: List<UdharContactEntity>,
    currentUserName: String,
    onSave: (ExpenseGroupEntity, List<GroupMemberEntity>) -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = RupeeFlowThemeTokens.colors
    var name by remember { mutableStateOf(existingGroup?.name ?: "") }
    var description by remember { mutableStateOf(existingGroup?.description ?: "") }
    var iconName by remember { mutableStateOf(existingGroup?.iconName ?: "Groups") }

    var draftMembers by remember {
        mutableStateOf(
            if (existingGroup == null) {
                listOf(GroupMemberEntity(groupId = 0L, name = currentUserName, isCurrentUser = true))
            } else emptyList()
        )
    }
    var manualMemberName by remember { mutableStateOf("") }
    var manualMemberPhone by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existingGroup == null) "Create Expense Group" else "Edit Group") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Group Name *") },
                    placeholder = { Text("e.g., Goa Trip, Flatmates, Office Lunch") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("group_name_input")
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description (Optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Group Icon", style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(GROUP_ICON_OPTIONS) { icon ->
                        val selected = iconName == icon
                        Surface(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .clickable { iconName = icon },
                            shape = CircleShape,
                            color = if (selected) MaterialTheme.colorScheme.primary else tokens.pill
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = categoryIconFor(icon),
                                    contentDescription = icon,
                                    tint = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }

                if (existingGroup == null) {
                    Text("Members (${draftMembers.size})", style = MaterialTheme.typography.labelMedium)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        draftMembers.forEachIndexed { idx, m ->
                            Surface(
                                shape = CircleShape,
                                color = tokens.mintSoftSurface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(m.name, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface)
                                    if (!m.isCurrentUser) {
                                        Icon(
                                            imageVector = Icons.Filled.Close,
                                            contentDescription = "Remove ${m.name}",
                                            modifier = Modifier
                                                .size(14.dp)
                                                .clickable { draftMembers = draftMembers.filterIndexed { i, _ -> i != idx } }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (existingContacts.isNotEmpty()) {
                        Text("Tap to add from Contacts", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(existingContacts) { c ->
                                val alreadyAdded = draftMembers.any { it.contactId == c.id || it.name.equals(c.name, ignoreCase = true) }
                                FilterChip(
                                    selected = alreadyAdded,
                                    onClick = {
                                        if (!alreadyAdded) {
                                            draftMembers = draftMembers + GroupMemberEntity(
                                                groupId = 0L,
                                                contactId = c.id,
                                                name = c.name,
                                                phoneNumber = c.phoneNumber
                                            )
                                        }
                                    },
                                    label = { Text(c.name) }
                                )
                            }
                        }
                    }

                    Text("Or Add Member Manually", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = manualMemberName,
                            onValueChange = { manualMemberName = it },
                            label = { Text("Member Name") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = {
                                val trimmed = manualMemberName.trim()
                                if (trimmed.isNotEmpty()) {
                                    draftMembers = draftMembers + GroupMemberEntity(
                                        groupId = 0L,
                                        name = trimmed,
                                        phoneNumber = manualMemberPhone.trim()
                                    )
                                    manualMemberName = ""
                                    manualMemberPhone = ""
                                }
                            },
                            enabled = manualMemberName.trim().isNotEmpty()
                        ) { Text("Add") }
                    }
                    OutlinedTextField(
                        value = manualMemberPhone,
                        onValueChange = { manualMemberPhone = it },
                        label = { Text("Phone (Optional)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmed = name.trim()
                    if (trimmed.isNotEmpty()) {
                        val grp = existingGroup?.copy(
                            name = trimmed,
                            iconName = iconName,
                            description = description.trim()
                        ) ?: ExpenseGroupEntity(
                            name = trimmed,
                            iconName = iconName,
                            description = description.trim()
                        )
                        onSave(grp, draftMembers)
                    }
                },
                enabled = name.trim().isNotEmpty(),
                modifier = Modifier.testTag("save_group_button")
            ) {
                Text(if (existingGroup == null) "Create Group" else "Save Changes")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun AddSingleGroupMemberDialog(
    groupId: Long,
    existingContacts: List<UdharContactEntity>,
    existingMemberNames: Set<String>,
    onAdd: (GroupMemberEntity) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Group Member") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                val availableContacts = existingContacts.filter { it.name.lowercase() !in existingMemberNames }
                if (availableContacts.isNotEmpty()) {
                    Text("Pick from Contacts", style = MaterialTheme.typography.labelMedium)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(availableContacts) { c ->
                            FilterChip(
                                selected = false,
                                onClick = {
                                    onAdd(
                                        GroupMemberEntity(
                                            groupId = groupId,
                                            contactId = c.id,
                                            name = c.name,
                                            phoneNumber = c.phoneNumber
                                        )
                                    )
                                },
                                label = { Text(c.name) }
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Member Name *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("Phone (Optional)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.trim().isNotEmpty()) {
                        onAdd(GroupMemberEntity(groupId = groupId, name = name.trim(), phoneNumber = phone.trim()))
                    }
                },
                enabled = name.trim().isNotEmpty()
            ) { Text("Add Member") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun GroupExpenseEditorDialog(
    groupId: Long,
    members: List<GroupMemberEntity>,
    categories: List<String>,
    existing: GroupExpenseWithSplits?,
    currency: CurrencyOption,
    datePattern: String,
    onSave: (GroupExpenseEntity, List<GroupExpenseSplitEntity>) -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = RupeeFlowThemeTokens.colors
    var amountText by remember {
        mutableStateOf(
            existing?.expense?.amount?.let {
                if (it % 1.0 == 0.0) it.toLong().toString() else it.toString()
            } ?: ""
        )
    }
    var title by remember { mutableStateOf(existing?.expense?.title ?: "") }
    var paidByMemberId by remember {
        mutableLongStateOf(existing?.expense?.paidByMemberId ?: members.firstOrNull()?.id ?: 0L)
    }
    var categoryName by remember { mutableStateOf(existing?.expense?.categoryName ?: categories.firstOrNull() ?: "Food & Dining") }
    var dateMillis by remember { mutableLongStateOf(existing?.expense?.dateMillis ?: System.currentTimeMillis()) }
    var receiptUri by remember { mutableStateOf(existing?.expense?.receiptUri ?: "") }
    var splitMethod by remember {
        mutableStateOf(
            existing?.expense?.let { e -> GroupSplitMethod.entries.firstOrNull { it.name == e.splitMethod } }
                ?: GroupSplitMethod.EQUAL
        )
    }

    val initialSelectedIds = remember(existing, members) {
        existing?.splits?.map { it.memberId }?.toSet()?.takeIf { it.isNotEmpty() }
            ?: members.map { it.id }.toSet()
    }
    var selectedMemberIds by remember { mutableStateOf(initialSelectedIds) }

    val customAmounts = remember(existing) {
        mutableStateMapOf<Long, String>().apply {
            existing?.splits?.forEach { sp ->
                put(sp.memberId, if (sp.shareAmount % 1.0 == 0.0) sp.shareAmount.toLong().toString() else sp.shareAmount.toString())
            }
        }
    }
    val customPercentages = remember(existing) {
        mutableStateMapOf<Long, String>().apply {
            existing?.splits?.forEach { sp ->
                if (sp.percentage > 0.0) put(sp.memberId, sp.percentage.toString())
            }
        }
    }

    var showDatePicker by remember { mutableStateOf(false) }

    val imagePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) receiptUri = uri.toString()
    }

    val totalAmount = amountText.toDoubleOrNull() ?: 0.0
    val activeMembers = members.filter { it.id in selectedMemberIds }

    val equalPreview = remember(totalAmount, activeMembers) {
        UdharAndGroupCalculator.computeEqualSplits(totalAmount, activeMembers.map { it.id }).toMap()
    }
    val customSum = activeMembers.sumOf { customAmounts[it.id]?.toDoubleOrNull() ?: 0.0 }
    val percentSum = activeMembers.sumOf { customPercentages[it.id]?.toDoubleOrNull() ?: 0.0 }

    val splitValid = when {
        totalAmount <= 0.0 || activeMembers.isEmpty() -> false
        splitMethod == GroupSplitMethod.EQUAL -> true
        splitMethod == GroupSplitMethod.CUSTOM -> abs(customSum - totalAmount) <= 0.05
        splitMethod == GroupSplitMethod.PERCENTAGE -> abs(percentSum - 100.0) <= 0.1
        else -> false
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Add Group Expense" else "Edit Group Expense") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { raw ->
                        val f = raw.filter { it.isDigit() || it == '.' }
                        if (f.count { it == '.' } <= 1) amountText = f
                    },
                    label = { Text("Total Amount (${currency.symbol}) *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("group_expense_amount_input")
                )

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Description *") },
                    placeholder = { Text("e.g., Hotel booking, Dinner, Cab") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("group_expense_title_input")
                )

                Text("Paid By", style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(members, key = { it.id }) { m ->
                        FilterChip(
                            selected = paidByMemberId == m.id,
                            onClick = { paidByMemberId = m.id },
                            label = { Text(m.name) }
                        )
                    }
                }

                // Date + Photo Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { showDatePicker = true },
                        shape = RoundedCornerShape(10.dp),
                        color = tokens.pill
                    ) {
                        Text(
                            text = DateUtils.formatDate(dateMillis, datePattern),
                            style = MaterialTheme.typography.labelLarge,
                            modifier = Modifier.padding(11.dp)
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            imagePicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Filled.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (receiptUri.isBlank()) "Photo" else "Attached")
                    }
                }

                Text("Category", style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(categories.ifEmpty { listOf("Food & Dining", "Travel", "Groceries", "Other") }) { cat ->
                        FilterChip(
                            selected = categoryName == cat,
                            onClick = { categoryName = cat },
                            label = { Text(cat) }
                        )
                    }
                }

                Text("Split Among Members (${activeMembers.size})", style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(members, key = { it.id }) { m ->
                        val included = m.id in selectedMemberIds
                        FilterChip(
                            selected = included,
                            onClick = {
                                selectedMemberIds = if (included && selectedMemberIds.size > 1) {
                                    selectedMemberIds - m.id
                                } else {
                                    selectedMemberIds + m.id
                                }
                            },
                            label = { Text(m.name) }
                        )
                    }
                }

                Text("Split Method", style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(GroupSplitMethod.entries) { method ->
                        FilterChip(
                            selected = splitMethod == method,
                            onClick = { splitMethod = method },
                            label = { Text(method.label) }
                        )
                    }
                }

                // Dynamic Split Preview / Inputs
                when (splitMethod) {
                    GroupSplitMethod.EQUAL -> {
                        Surface(shape = RoundedCornerShape(12.dp), color = tokens.pill, modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                activeMembers.forEach { m ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(m.name, style = MaterialTheme.typography.bodySmall)
                                        Text(
                                            CurrencyFormatter.format(equalPreview[m.id] ?: 0.0, currency),
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }
                    }

                    GroupSplitMethod.CUSTOM -> {
                        val diff = UdharAndGroupCalculator.round2(totalAmount - customSum)
                        Text(
                            text = if (abs(diff) <= 0.05) "Custom amounts match total"
                            else if (diff > 0) "Remaining to assign: ${CurrencyFormatter.format(diff, currency)}"
                            else "Exceeded by: ${CurrencyFormatter.format(abs(diff), currency)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (abs(diff) <= 0.05) tokens.positive else tokens.negative
                        )
                        activeMembers.forEach { m ->
                            OutlinedTextField(
                                value = customAmounts[m.id] ?: "",
                                onValueChange = { raw ->
                                    val f = raw.filter { it.isDigit() || it == '.' }
                                    if (f.count { it == '.' } <= 1) customAmounts[m.id] = f
                                },
                                label = { Text("${m.name}'s Share (${currency.symbol})") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    GroupSplitMethod.PERCENTAGE -> {
                        val diffPct = UdharAndGroupCalculator.round2(100.0 - percentSum)
                        Text(
                            text = if (abs(diffPct) <= 0.1) "Total: 100%"
                            else "Assigned: ${UdharAndGroupCalculator.round2(percentSum)}% (must total 100%)",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (abs(diffPct) <= 0.1) tokens.positive else tokens.negative
                        )
                        activeMembers.forEach { m ->
                            OutlinedTextField(
                                value = customPercentages[m.id] ?: "",
                                onValueChange = { raw ->
                                    val f = raw.filter { it.isDigit() || it == '.' }
                                    if (f.count { it == '.' } <= 1) customPercentages[m.id] = f
                                },
                                label = { Text("${m.name} (%)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val computedSplits: List<GroupExpenseSplitEntity> = when (splitMethod) {
                        GroupSplitMethod.EQUAL -> {
                            val pct = if (activeMembers.isNotEmpty()) UdharAndGroupCalculator.round2(100.0 / activeMembers.size) else 0.0
                            UdharAndGroupCalculator.computeEqualSplits(totalAmount, activeMembers.map { it.id }).map { (mId, share) ->
                                GroupExpenseSplitEntity(expenseId = existing?.expense?.id ?: 0L, memberId = mId, shareAmount = share, percentage = pct)
                            }
                        }
                        GroupSplitMethod.CUSTOM -> {
                            activeMembers.map { m ->
                                val share = UdharAndGroupCalculator.round2(customAmounts[m.id]?.toDoubleOrNull() ?: 0.0)
                                val pct = if (totalAmount > 0.0) UdharAndGroupCalculator.round2((share / totalAmount) * 100.0) else 0.0
                                GroupExpenseSplitEntity(expenseId = existing?.expense?.id ?: 0L, memberId = m.id, shareAmount = share, percentage = pct)
                            }
                        }
                        GroupSplitMethod.PERCENTAGE -> {
                            val pctPairs = activeMembers.map { m -> m.id to (customPercentages[m.id]?.toDoubleOrNull() ?: 0.0) }
                            UdharAndGroupCalculator.computePercentageSplits(totalAmount, pctPairs).map { (mId, share, pct) ->
                                GroupExpenseSplitEntity(expenseId = existing?.expense?.id ?: 0L, memberId = mId, shareAmount = share, percentage = pct)
                            }
                        }
                    }
                    val finalTitle = title.trim().ifEmpty { "$categoryName Split" }
                    val entity = existing?.expense?.copy(
                        title = finalTitle,
                        amount = totalAmount,
                        paidByMemberId = paidByMemberId,
                        categoryName = categoryName,
                        dateMillis = dateMillis,
                        splitMethod = splitMethod.name,
                        receiptUri = receiptUri
                    ) ?: GroupExpenseEntity(
                        groupId = groupId,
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
                modifier = Modifier.testTag("save_group_expense_button")
            ) {
                Text(if (existing == null) "Save Expense" else "Update Expense")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )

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
}
