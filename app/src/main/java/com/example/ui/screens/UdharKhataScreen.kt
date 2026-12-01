package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Search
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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.local.ExpenseGroupEntity
import com.example.data.local.GroupExpenseEntity
import com.example.data.local.GroupExpenseSplitEntity
import com.example.data.local.GroupMemberEntity
import com.example.data.local.UdharContactEntity
import com.example.data.local.UdharTransactionEntity
import com.example.data.model.PaymentMethod
import com.example.data.model.UdharTransactionType
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.RupeeFlowCard
import com.example.ui.components.RupeeFlowSegmentedTabs
import com.example.ui.components.SegmentTabItem
import com.example.ui.theme.RupeeFlowThemeTokens
import com.example.util.CurrencyFormatter
import com.example.util.DateUtils
import com.example.util.GroupExpenseWithSplits
import com.example.util.UdharBalanceStatus
import com.example.util.UdharContactSummary
import com.example.viewmodel.RupeeFlowUiState
import java.util.Locale
import kotlin.math.abs

@Composable
fun UdharKhataScreen(
    state: RupeeFlowUiState,
    activeSegment: String,
    onSegmentChange: (String) -> Unit,
    selectedContactId: Long?,
    onSelectContact: (Long?) -> Unit,
    selectedGroupId: Long?,
    onSelectGroup: (Long?) -> Unit,
    onRequestAddFriend: () -> Unit,
    onRequestCreateGroup: () -> Unit,
    onRequestAddGroupExpense: (Long) -> Unit,
    onRequestEditGroupExpense: (Long, GroupExpenseWithSplits) -> Unit,
    onBack: (() -> Unit)? = null,
    onSaveContact: (UdharContactEntity, ((Long) -> Unit)?) -> Unit,
    onDeleteContact: (Long) -> Unit,
    onSaveUdharTransaction: (UdharTransactionEntity) -> Unit,
    onDeleteUdharTransaction: (Long) -> Unit,
    onMarkContactSettled: (Long, Double) -> Unit,
    onSaveGroup: (ExpenseGroupEntity, List<GroupMemberEntity>, ((Long) -> Unit)?) -> Unit,
    onAddGroupMember: (GroupMemberEntity) -> Unit,
    onDeleteGroupMember: (Long) -> Unit,
    onDeleteGroup: (Long) -> Unit,
    onSaveGroupExpense: (GroupExpenseEntity, List<GroupExpenseSplitEntity>) -> Unit,
    onDeleteGroupExpense: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    if (onBack != null) {
        BackHandler { onBack() }
    }

    val tokens = RupeeFlowThemeTokens.colors
    val currency = state.settings.currency

    var searchQuery by remember { mutableStateOf("") }
    var statusFilter by remember { mutableStateOf<UdharBalanceStatus?>(null) }

    val activeContactSummary = remember(selectedContactId, state.udharContacts) {
        selectedContactId?.let { id -> state.udharContacts.firstOrNull { it.contact.id == id } }
    }
    val activeGroupSummary = remember(selectedGroupId, state.groups) {
        selectedGroupId?.let { id -> state.groups.firstOrNull { it.group.id == id } }
    }

    if (activeContactSummary != null) {
        UdharContactDetailScreen(
            summary = activeContactSummary,
            allContacts = state.udharContacts.map { it.contact },
            currency = currency,
            datePattern = state.settings.dateFormat.pattern,
            onBack = { onSelectContact(null) },
            onSaveContact = { c -> onSaveContact(c, null) },
            onDeleteContact = { id ->
                onDeleteContact(id)
                onSelectContact(null)
            },
            onSaveTransaction = onSaveUdharTransaction,
            onDeleteTransaction = onDeleteUdharTransaction,
            onMarkSettled = { onMarkContactSettled(activeContactSummary.contact.id, activeContactSummary.netBalance) },
            modifier = modifier
        )
        return
    }

    if (activeGroupSummary != null) {
        GroupDetailScreen(
            summary = activeGroupSummary,
            state = state,
            onBack = { onSelectGroup(null) },
            onRequestAddExpense = { onRequestAddGroupExpense(activeGroupSummary.group.id) },
            onRequestEditExpense = { exp -> onRequestEditGroupExpense(activeGroupSummary.group.id, exp) },
            onSaveGroup = onSaveGroup,
            onAddMember = onAddGroupMember,
            onDeleteMember = onDeleteGroupMember,
            onDeleteGroup = { id ->
                onDeleteGroup(id)
                onSelectGroup(null)
            },
            onSaveExpense = onSaveGroupExpense,
            onDeleteExpense = onDeleteGroupExpense,
            modifier = modifier
        )
        return
    }

    val filteredContacts = remember(state.udharContacts, searchQuery, statusFilter) {
        val q = searchQuery.trim().lowercase(Locale.getDefault())
        state.udharContacts.filter { item ->
            if (statusFilter != null && item.status != statusFilter) return@filter false
            if (q.isNotEmpty()) {
                val match = item.contact.name.lowercase(Locale.getDefault()).contains(q) ||
                    item.contact.phoneNumber.lowercase(Locale.getDefault()).contains(q) ||
                    item.contact.notes.lowercase(Locale.getDefault()).contains(q)
                if (!match) return@filter false
            }
            true
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(tokens.canvas),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 116.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header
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
                    if (onBack != null) {
                        Surface(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .clickable { onBack() }
                                .testTag("udhar_back_button"),
                            shape = CircleShape,
                            color = tokens.card,
                            border = BorderStroke(1.dp, tokens.border)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", modifier = Modifier.size(20.dp))
                            }
                        }
                    }
                    Column {
                        Text(
                            text = if (activeSegment == "groups") "Groups" else "Len-Den",
                            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (activeSegment == "groups") "${state.groups.size} group(s)" else "${state.udharContacts.size} friend(s)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Top Segmented Switcher: Friends | Groups
        item {
            RupeeFlowSegmentedTabs(
                items = listOf(
                    SegmentTabItem("contacts", "Friends", Icons.Filled.Person),
                    SegmentTabItem("groups", "Groups", Icons.Filled.Groups)
                ),
                selectedId = activeSegment,
                onSelect = onSegmentChange
            )
        }

        if (activeSegment == "contacts") {
            // Udhar Overall Summary Card
            item {
                val u = state.udharSummary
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
                                Brush.radialGradient(
                                    colors = listOf(
                                        tokens.mintHeroAura.copy(alpha = if (tokens.isDark) 0.4f else 0.72f),
                                        tokens.card
                                    ),
                                    radius = 640f
                                )
                            )
                            .padding(16.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(16.dp),
                                    color = tokens.mintSoftSurface
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Text(
                                            text = "YOU WILL GET",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = tokens.positive
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            text = CurrencyFormatter.format(u.totalOutstandingReceivable, currency),
                                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                                            color = tokens.positive,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${u.contactsYouGetCount} contact(s)",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                Surface(
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(16.dp),
                                    color = tokens.negativeSoft
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Text(
                                            text = "YOU WILL PAY",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = tokens.negative
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            text = CurrencyFormatter.format(u.totalOutstandingPayable, currency),
                                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                                            color = tokens.negative,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${u.contactsYouPayCount} contact(s)",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Total Lent: ${CurrencyFormatter.formatCompact(u.totalToReceive, currency)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "Total Borrowed: ${CurrencyFormatter.formatCompact(u.totalToPay, currency)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "Settled: ${u.settledContactsCount}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // Search Contacts
            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search contacts by name or mobile...") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("udhar_contact_search_input")
                )
            }

            // Status Filter Chips
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = statusFilter == null,
                            onClick = { statusFilter = null },
                            label = { Text("All (${state.udharContacts.size})") }
                        )
                    }
                    item {
                        FilterChip(
                            selected = statusFilter == UdharBalanceStatus.YOU_GET,
                            onClick = { statusFilter = UdharBalanceStatus.YOU_GET },
                            label = { Text("You Get (${state.udharSummary.contactsYouGetCount})") }
                        )
                    }
                    item {
                        FilterChip(
                            selected = statusFilter == UdharBalanceStatus.YOU_PAY,
                            onClick = { statusFilter = UdharBalanceStatus.YOU_PAY },
                            label = { Text("You Pay (${state.udharSummary.contactsYouPayCount})") }
                        )
                    }
                    item {
                        FilterChip(
                            selected = statusFilter == UdharBalanceStatus.SETTLED,
                            onClick = { statusFilter = UdharBalanceStatus.SETTLED },
                            label = { Text("Settled (${state.udharSummary.settledContactsCount})") }
                        )
                    }
                }
            }

            if (filteredContacts.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Filled.PersonAdd,
                        title = if (state.udharContacts.isEmpty()) "No friends added yet" else "No matching friends",
                        subtitle = "Tap + to add a friend manually or import from phone contacts to track money lent, borrowed, and repayments.",
                        actionLabel = "Add Friend",
                        onAction = onRequestAddFriend
                    )
                }
            } else {
                items(filteredContacts, key = { it.contact.id }) { summary ->
                    UdharContactCard(
                        summary = summary,
                        currency = currency,
                        onClick = { onSelectContact(summary.contact.id) }
                    )
                }
            }
        } else {
            // Groups Section inside Len-Den
            item {
                GroupsContent(
                    state = state,
                    onOpenGroup = onSelectGroup,
                    onRequestCreateGroup = onRequestCreateGroup
                )
            }
        }
    }
}

@Composable
private fun UdharContactCard(
    summary: UdharContactSummary,
    currency: com.example.data.model.CurrencyOption,
    onClick: () -> Unit
) {
    val tokens = RupeeFlowThemeTokens.colors
    val (badgeBg, badgeFg, amtText) = when (summary.status) {
        UdharBalanceStatus.YOU_GET -> Triple(
            tokens.mintChipBg,
            tokens.positive,
            CurrencyFormatter.format(summary.outstandingReceivable, currency)
        )
        UdharBalanceStatus.YOU_PAY -> Triple(
            tokens.negativeSoft,
            tokens.negative,
            CurrencyFormatter.format(summary.outstandingPayable, currency)
        )
        UdharBalanceStatus.SETTLED -> Triple(
            tokens.pill,
            MaterialTheme.colorScheme.onSurfaceVariant,
            "Settled"
        )
    }

    val initials = summary.contact.name.trim()
        .split(" ")
        .filter { it.isNotEmpty() }
        .take(2)
        .joinToString("") { it.first().uppercase() }
        .ifEmpty { "?" }

    RupeeFlowCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .testTag("udhar_contact_card_${summary.contact.id}"),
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
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(badgeBg),
                    contentAlignment = Alignment.Center
                ) {
                    if (summary.contact.photoUri.isNotBlank()) {
                        AsyncImage(
                            model = summary.contact.photoUri,
                            contentDescription = summary.contact.name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Text(
                            text = initials,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = badgeFg
                        )
                    }
                }
                Column {
                    Text(
                        text = summary.contact.name,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = buildString {
                            if (summary.contact.phoneNumber.isNotBlank()) {
                                append(summary.contact.phoneNumber)
                                append(" • ")
                            }
                            append("${summary.transactions.size} entries")
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            Column(horizontalAlignment = Alignment.End) {
                if (summary.status != UdharBalanceStatus.SETTLED) {
                    Text(
                        text = amtText,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = badgeFg
                    )
                }
                Surface(shape = CircleShape, color = badgeBg) {
                    Text(
                        text = summary.status.label,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = badgeFg,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun UdharContactDetailScreen(
    summary: UdharContactSummary,
    allContacts: List<UdharContactEntity>,
    currency: com.example.data.model.CurrencyOption,
    datePattern: String,
    onBack: () -> Unit,
    onSaveContact: (UdharContactEntity) -> Unit,
    onDeleteContact: (Long) -> Unit,
    onSaveTransaction: (UdharTransactionEntity) -> Unit,
    onDeleteTransaction: (Long) -> Unit,
    onMarkSettled: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    val tokens = RupeeFlowThemeTokens.colors
    var showEditContact by remember { mutableStateOf(false) }
    var showDeleteContactConfirm by remember { mutableStateOf(false) }
    var showSettleConfirm by remember { mutableStateOf(false) }
    var activeTxEditorType by remember { mutableStateOf<UdharTransactionType?>(null) }
    var editingTx by remember { mutableStateOf<UdharTransactionEntity?>(null) }
    var deletingTx by remember { mutableStateOf<UdharTransactionEntity?>(null) }

    val (statusBg, statusFg, balanceHeading) = when (summary.status) {
        UdharBalanceStatus.YOU_GET -> Triple(tokens.mintChipBg, tokens.positive, "Remaining You Will Get")
        UdharBalanceStatus.YOU_PAY -> Triple(tokens.negativeSoft, tokens.negative, "Remaining You Need to Pay")
        UdharBalanceStatus.SETTLED -> Triple(tokens.pill, MaterialTheme.colorScheme.onSurfaceVariant, "Account Settled")
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(tokens.canvas),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 116.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Top Header with Profile Photo, Edit / Delete Contact
        item {
            val initials = summary.contact.name.trim()
                .split(" ")
                .filter { it.isNotEmpty() }
                .take(2)
                .joinToString("") { it.first().uppercase() }
                .ifEmpty { "?" }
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
                            .testTag("udhar_detail_back_button"),
                        shape = CircleShape,
                        color = tokens.card,
                        border = BorderStroke(1.dp, tokens.border)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", modifier = Modifier.size(20.dp))
                        }
                    }
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(statusBg),
                        contentAlignment = Alignment.Center
                    ) {
                        if (summary.contact.photoUri.isNotBlank()) {
                            AsyncImage(
                                model = summary.contact.photoUri,
                                contentDescription = summary.contact.name,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Text(
                                text = initials,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = statusFg
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = summary.contact.name,
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (summary.contact.phoneNumber.isNotBlank()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Filled.Phone, contentDescription = null, modifier = Modifier.size(13.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    text = summary.contact.phoneNumber,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
                Row {
                    IconButton(onClick = { showEditContact = true }) {
                        Icon(Icons.Filled.Edit, contentDescription = "Edit contact")
                    }
                    IconButton(onClick = { showDeleteContactConfirm = true }) {
                        Icon(Icons.Filled.Delete, contentDescription = "Delete contact", tint = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }

        // Balance Breakdown Card
        item {
            RupeeFlowCard(modifier = Modifier.fillMaxWidth(), contentPadding = 16.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(balanceHeading, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = if (summary.status == UdharBalanceStatus.SETTLED) {
                                CurrencyFormatter.format(0.0, currency)
                            } else {
                                CurrencyFormatter.format(abs(summary.netBalance), currency)
                            },
                            style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = statusFg
                        )
                    }
                    Surface(shape = CircleShape, color = statusBg) {
                        Text(
                            text = summary.status.label,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = statusFg,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SummaryStatPill("Total Lent", CurrencyFormatter.format(summary.totalLent, currency, false), tokens.positive, Modifier.weight(1f))
                    SummaryStatPill("Received", CurrencyFormatter.format(summary.totalReceived, currency, false), tokens.positive, Modifier.weight(1f))
                }
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SummaryStatPill("Borrowed", CurrencyFormatter.format(summary.totalBorrowed, currency, false), tokens.negative, Modifier.weight(1f))
                    SummaryStatPill("Paid Back", CurrencyFormatter.format(summary.totalPaid, currency, false), tokens.warning, Modifier.weight(1f))
                }

                if (summary.status != UdharBalanceStatus.SETTLED) {
                    Spacer(Modifier.height(12.dp))
                    OutlinedButton(
                        onClick = { showSettleConfirm = true },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("mark_udhar_settled_button")
                    ) {
                        Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Mark as Settled")
                    }
                }
            }
        }

        // 4 Quick Udhar Entry Action Buttons
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            editingTx = null
                            activeTxEditorType = UdharTransactionType.LENT
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("udhar_action_lent")
                    ) {
                        Icon(Icons.Filled.ArrowUpward, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("You Lent", maxLines = 1)
                    }
                    Button(
                        onClick = {
                            editingTx = null
                            activeTxEditorType = UdharTransactionType.BORROWED
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = tokens.negative),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("udhar_action_borrowed")
                    ) {
                        Icon(Icons.Filled.ArrowDownward, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("You Borrowed", maxLines = 1)
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            editingTx = null
                            activeTxEditorType = UdharTransactionType.PAYMENT_RECEIVED
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("udhar_action_received")
                    ) {
                        Text("+ Got Payment", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = {
                            editingTx = null
                            activeTxEditorType = UdharTransactionType.PAYMENT_GIVEN
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("udhar_action_paid_back")
                    ) {
                        Text("+ Paid Back", maxLines = 1)
                    }
                }
            }
        }

        // Transaction History Header
        item {
            Text(
                text = "Transaction History (${summary.transactions.size})",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        if (summary.transactions.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Filled.Add,
                    title = "No Udhar entries with ${summary.contact.name}",
                    subtitle = "Use the buttons above to record lent money, borrowed money, or full/partial repayments."
                )
            }
        } else {
            items(summary.transactions, key = { it.id }) { tx ->
                val ut = UdharTransactionType.entries.firstOrNull { it.name == tx.type } ?: UdharTransactionType.LENT
                val isPositiveSide = ut == UdharTransactionType.LENT || ut == UdharTransactionType.PAYMENT_RECEIVED
                val amtColor = when (ut) {
                    UdharTransactionType.LENT, UdharTransactionType.PAYMENT_RECEIVED -> tokens.positive
                    UdharTransactionType.BORROWED -> tokens.negative
                    UdharTransactionType.PAYMENT_GIVEN -> tokens.warning
                }
                val pmLabel = PaymentMethod.entries.firstOrNull { it.name == tx.paymentMethod }?.shortLabel ?: tx.paymentMethod

                RupeeFlowCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            editingTx = tx
                            activeTxEditorType = ut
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
                            Text(
                                text = ut.label,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = amtColor
                            )
                            Text(
                                text = "${DateUtils.formatDate(tx.dateMillis, datePattern)} • $pmLabel",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (tx.notes.isNotBlank()) {
                                Text(
                                    text = tx.notes,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = tokens.mutedText,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Spacer(Modifier.width(8.dp))
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = (if (isPositiveSide) "" else "-") + CurrencyFormatter.format(tx.amount, currency),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = amtColor
                            )
                            Row {
                                IconButton(
                                    onClick = {
                                        editingTx = tx
                                        activeTxEditorType = ut
                                    },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(Icons.Filled.Edit, contentDescription = "Edit entry", modifier = Modifier.size(16.dp))
                                }
                                IconButton(
                                    onClick = { deletingTx = tx },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(Icons.Filled.Delete, contentDescription = "Delete entry", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEditContact) {
        UdharContactEditorDialog(
            existing = summary.contact,
            onSave = {
                onSaveContact(it)
                showEditContact = false
            },
            onDismiss = { showEditContact = false }
        )
    }

    if (showDeleteContactConfirm) {
        ConfirmDeleteDialog(
            title = "Delete ${summary.contact.name}?",
            message = "Delete this contact and all ${summary.transactions.size} Udhar record(s)? This cannot be undone.",
            onConfirm = {
                onDeleteContact(summary.contact.id)
                showDeleteContactConfirm = false
            },
            onDismiss = { showDeleteContactConfirm = false }
        )
    }

    if (showSettleConfirm) {
        val settleDesc = if (summary.netBalance > 0) {
            "Record a Payment Received of ${CurrencyFormatter.format(summary.outstandingReceivable, currency)} from ${summary.contact.name} to mark this account as Settled?"
        } else {
            "Record a Payment Given of ${CurrencyFormatter.format(summary.outstandingPayable, currency)} to ${summary.contact.name} to mark this account as Settled?"
        }
        AlertDialog(
            onDismissRequest = { showSettleConfirm = false },
            title = { Text("Mark Account as Settled?") },
            text = { Text(settleDesc) },
            confirmButton = {
                Button(onClick = {
                    onMarkSettled()
                    showSettleConfirm = false
                }) { Text("Confirm Settle") }
            },
            dismissButton = {
                TextButton(onClick = { showSettleConfirm = false }) { Text("Cancel") }
            }
        )
    }

    activeTxEditorType?.let { type ->
        UdharTransactionEditorDialog(
            initialType = type,
            contacts = allContacts,
            lockedContactId = summary.contact.id,
            existing = editingTx,
            currency = currency,
            datePattern = datePattern,
            onCreateContactInline = { _, _ -> },
            onSave = { tx ->
                onSaveTransaction(tx)
                activeTxEditorType = null
                editingTx = null
            },
            onDismiss = {
                activeTxEditorType = null
                editingTx = null
            }
        )
    }

    deletingTx?.let { tx ->
        ConfirmDeleteDialog(
            title = "Delete Udhar Entry?",
            message = "Delete this ${CurrencyFormatter.format(tx.amount, currency)} record? Outstanding balance will recalculate immediately.",
            onConfirm = {
                onDeleteTransaction(tx.id)
                deletingTx = null
            },
            onDismiss = { deletingTx = null }
        )
    }
}

@Composable
private fun SummaryStatPill(
    label: String,
    value: String,
    valueColor: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    val tokens = RupeeFlowThemeTokens.colors
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = tokens.pill
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = valueColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
