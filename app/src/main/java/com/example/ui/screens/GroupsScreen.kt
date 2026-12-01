package com.example.ui.screens

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.ContactsContract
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
import androidx.compose.material.icons.filled.Contacts
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Sort
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.example.data.local.ExpenseGroupEntity
import com.example.data.local.GroupExpenseEntity
import com.example.data.local.GroupExpenseSplitEntity
import com.example.data.local.GroupMemberEntity
import com.example.data.local.UdharContactEntity
import com.example.data.model.GroupSplitMethod
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.RupeeFlowCard
import com.example.ui.components.categoryIconFor
import com.example.ui.theme.RupeeFlowThemeTokens
import com.example.util.CurrencyFormatter
import com.example.util.DateUtils
import com.example.util.GroupExpenseWithSplits
import com.example.util.GroupSettlementSuggestion
import com.example.util.GroupSummary
import com.example.util.UdharAndGroupCalculator
import com.example.viewmodel.RupeeFlowUiState
import java.util.Locale
import kotlin.math.abs

private val GROUP_ICON_OPTIONS = listOf(
    "Groups", "Flight", "Home", "Restaurant", "Celebration", "Work", "ShoppingBag", "DirectionsTransit"
)

private val GROUP_TEMPLATES = listOf(
    "Goa Trip" to "Flight",
    "Friends Trip" to "DirectionsTransit",
    "Office Party" to "Celebration",
    "Family Expenses" to "Home",
    "Room Expenses" to "Home"
)

private enum class GroupSortMode(val label: String) {
    RECENT_ACTIVITY("Recent Activity"),
    HIGHEST_AMOUNT("Highest Amount"),
    LOWEST_AMOUNT("Lowest Amount")
}

private enum class GroupHistoryFilter(val label: String) {
    ALL("All"),
    EXPENSES("Expenses"),
    SETTLEMENTS("Settlements")
}

private fun currentUserNetBalance(gs: GroupSummary): Double {
    val me = gs.memberBalances.firstOrNull { it.member.isCurrentUser }
        ?: gs.memberBalances.firstOrNull()
    return me?.netBalance ?: 0.0
}

@Composable
fun GroupsContent(
    state: RupeeFlowUiState,
    onOpenGroup: (Long) -> Unit,
    onRequestCreateGroup: () -> Unit
) {
    val tokens = RupeeFlowThemeTokens.colors
    val currency = state.settings.currency

    var searchQuery by remember { mutableStateOf("") }
    var sortMode by remember { mutableStateOf(GroupSortMode.RECENT_ACTIVITY) }
    var showSortMenu by remember { mutableStateOf(false) }

    // Aggregate Total You Get & Total You Pay across all groups
    val totalYouGetAcrossGroups = remember(state.groups) {
        UdharAndGroupCalculator.round2(
            state.groups.sumOf { gs ->
                val net = currentUserNetBalance(gs)
                if (net > 0.005) net else 0.0
            }
        )
    }
    val totalYouPayAcrossGroups = remember(state.groups) {
        UdharAndGroupCalculator.round2(
            state.groups.sumOf { gs ->
                val net = currentUserNetBalance(gs)
                if (net < -0.005) abs(net) else 0.0
            }
        )
    }

    val displayedGroups = remember(state.groups, searchQuery, sortMode) {
        val q = searchQuery.trim().lowercase(Locale.getDefault())
        val filtered = if (q.isEmpty()) {
            state.groups
        } else {
            state.groups.filter { gs ->
                gs.group.name.lowercase(Locale.getDefault()).contains(q) ||
                    gs.group.description.lowercase(Locale.getDefault()).contains(q) ||
                    gs.members.any { it.name.lowercase(Locale.getDefault()).contains(q) }
            }
        }
        when (sortMode) {
            GroupSortMode.RECENT_ACTIVITY -> filtered.sortedByDescending { gs ->
                gs.expenses.maxOfOrNull { it.expense.dateMillis } ?: gs.group.createdAt
            }
            GroupSortMode.HIGHEST_AMOUNT -> filtered.sortedByDescending { it.totalGroupExpense }
            GroupSortMode.LOWEST_AMOUNT -> filtered.sortedBy { it.totalGroupExpense }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Heading + Sort
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Groups",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Trips, flatmates, office & shared splits",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Box {
                Surface(
                    modifier = Modifier
                        .defaultMinSize(minHeight = 40.dp)
                        .clip(CircleShape)
                        .clickable { showSortMenu = true }
                        .testTag("groups_sort_button"),
                    shape = CircleShape,
                    color = tokens.card,
                    border = BorderStroke(1.dp, tokens.border)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Filled.Sort, contentDescription = "Sort groups", modifier = Modifier.size(16.dp))
                        Text(
                            text = sortMode.label,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold)
                        )
                    }
                }
                DropdownMenu(
                    expanded = showSortMenu,
                    onDismissRequest = { showSortMenu = false }
                ) {
                    GroupSortMode.entries.forEach { mode ->
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = mode.label,
                                    fontWeight = if (sortMode == mode) FontWeight.Bold else FontWeight.Normal
                                )
                            },
                            onClick = {
                                sortMode = mode
                                showSortMenu = false
                            }
                        )
                    }
                }
            }
        }

        // Overall Group Summary Strip: Total You Get & Total You Pay
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(18.dp),
                color = tokens.mintSoftSurface,
                border = BorderStroke(1.dp, tokens.positive.copy(alpha = 0.2f))
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "TOTAL YOU GET",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = tokens.positive
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = CurrencyFormatter.format(totalYouGetAcrossGroups, currency),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = tokens.positive,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Surface(
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(18.dp),
                color = tokens.negativeSoft,
                border = BorderStroke(1.dp, tokens.negative.copy(alpha = 0.2f))
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "TOTAL YOU PAY",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = tokens.negative
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = CurrencyFormatter.format(totalYouPayAcrossGroups, currency),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = tokens.negative,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Search Bar
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Search groups or members...") },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { searchQuery = "" }) {
                        Icon(Icons.Filled.Close, contentDescription = "Clear search")
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("groups_search_input")
        )

        if (displayedGroups.isEmpty()) {
            EmptyStateCard(
                icon = Icons.Filled.Groups,
                title = if (state.groups.isEmpty()) "No expense groups yet" else "No matching groups",
                subtitle = if (state.groups.isEmpty()) {
                    "Tap the + button to create a group for trips, flatmates, office parties, or family expenses."
                } else {
                    "Try a different search keyword or create a new group."
                },
                actionLabel = "Create Group",
                onAction = onRequestCreateGroup
            )
        } else {
            displayedGroups.forEach { gs ->
                val myNet = currentUserNetBalance(gs)
                val statusTriple = when {
                    gs.expenses.isEmpty() -> Triple(
                        tokens.pill,
                        MaterialTheme.colorScheme.onSurfaceVariant,
                        "No entries yet"
                    )
                    myNet > 0.005 -> Triple(
                        tokens.mintChipBg,
                        tokens.positive,
                        "You get ${CurrencyFormatter.formatCompact(myNet, currency)}"
                    )
                    myNet < -0.005 -> Triple(
                        tokens.negativeSoft,
                        tokens.negative,
                        "You pay ${CurrencyFormatter.formatCompact(abs(myNet), currency)}"
                    )
                    gs.isFullySettled -> Triple(tokens.mintChipBg, tokens.positive, "Settled")
                    else -> Triple(tokens.accentChipBg, MaterialTheme.colorScheme.primary, "${gs.settlements.size} pending")
                }

                RupeeFlowCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenGroup(gs.group.id) }
                        .testTag("group_card_${gs.group.id}"),
                    cornerRadius = 20.dp,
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
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(tokens.accentChipBg),
                                contentAlignment = Alignment.Center
                            ) {
                                if (gs.group.photoUri.isNotBlank()) {
                                    AsyncImage(
                                        model = gs.group.photoUri,
                                        contentDescription = gs.group.name,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Icon(
                                        imageVector = categoryIconFor(gs.group.iconName),
                                        contentDescription = gs.group.name,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                            Column {
                                Text(
                                    text = gs.group.name,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (gs.expenses.isEmpty()) {
                                        "${gs.members.size} members • No entries yet"
                                    } else {
                                        "${gs.members.size} members • ${gs.expenses.size} entries"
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
                            Text(
                                text = CurrencyFormatter.format(gs.totalGroupExpense, currency),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(Modifier.height(3.dp))
                            Surface(
                                shape = CircleShape,
                                color = statusTriple.first
                            ) {
                                Text(
                                    text = statusTriple.third,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = statusTriple.second,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun GroupDetailScreen(
    summary: GroupSummary,
    state: RupeeFlowUiState,
    onBack: () -> Unit,
    onRequestAddExpense: () -> Unit,
    onRequestEditExpense: (GroupExpenseWithSplits) -> Unit,
    onSaveGroup: (ExpenseGroupEntity, List<GroupMemberEntity>, ((Long) -> Unit)?) -> Unit,
    onAddMember: (GroupMemberEntity) -> Unit,
    onDeleteMember: (Long) -> Unit,
    onDeleteGroup: (Long) -> Unit,
    onSaveExpense: (GroupExpenseEntity, List<GroupExpenseSplitEntity>) -> Unit,
    onDeleteExpense: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val tokens = RupeeFlowThemeTokens.colors
    val currency = state.settings.currency
    val datePattern = state.settings.dateFormat.pattern

    var showSearchBar by remember { mutableStateOf(false) }
    var expenseSearchQuery by remember { mutableStateOf("") }
    var historyFilter by remember { mutableStateOf(GroupHistoryFilter.ALL) }
    var showOverflowMenu by remember { mutableStateOf(false) }
    var deletingExpense by remember { mutableStateOf<GroupExpenseEntity?>(null) }
    var showEditGroupDialog by remember { mutableStateOf(false) }
    var showDeleteGroupConfirm by remember { mutableStateOf(false) }
    var showAddMemberDialog by remember { mutableStateOf(false) }
    var confirmingSettlement by remember { mutableStateOf<GroupSettlementSuggestion?>(null) }
    var contactFeedback by remember { mutableStateOf<String?>(null) }

    // Lazy-permission Phone Contacts Picker directly from Group Details
    val contactPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val uri = result.data?.data ?: return@rememberLauncherForActivityResult
            val parsed = extractContactNameAndPhone(context, uri)
            if (parsed != null && parsed.first.isNotBlank()) {
                val alreadyIn = summary.members.any { it.name.equals(parsed.first, ignoreCase = true) }
                if (!alreadyIn) {
                    onAddMember(
                        GroupMemberEntity(
                            groupId = summary.group.id,
                            name = parsed.first,
                            phoneNumber = parsed.second
                        )
                    )
                    contactFeedback = "${parsed.first} added to ${summary.group.name}"
                } else {
                    contactFeedback = "${parsed.first} is already in this group"
                }
            }
        }
    }

    val contactsPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            val intent = Intent(Intent.ACTION_PICK, ContactsContract.CommonDataKinds.Phone.CONTENT_URI)
            contactPickerLauncher.launch(intent)
        } else {
            contactFeedback = "Contacts permission denied. Use Add People to enter manually."
        }
    }

    fun launchAddFromContacts() {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_CONTACTS
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            val intent = Intent(Intent.ACTION_PICK, ContactsContract.CommonDataKinds.Phone.CONTENT_URI)
            contactPickerLauncher.launch(intent)
        } else {
            contactsPermissionLauncher.launch(Manifest.permission.READ_CONTACTS)
        }
    }

    fun shareJoinInvite() {
        val memberNames = summary.members.joinToString(", ") { it.name }
        val shareText = buildString {
            appendLine("Join my expense group \"${summary.group.name}\" on Hisab Khata-AI!")
            if (summary.group.description.isNotBlank()) {
                appendLine(summary.group.description)
            }
            appendLine("Members (${summary.members.size}): $memberNames")
            appendLine("Total Spent: ${CurrencyFormatter.format(summary.totalGroupExpense, currency)}")
            if (summary.settlements.isNotEmpty()) {
                appendLine("Pending Settlements:")
                summary.settlements.take(5).forEach { s ->
                    appendLine("• ${s.fromMember.name} → ${s.toMember.name}: ${CurrencyFormatter.format(s.amount, currency)}")
                }
            } else {
                appendLine("Status: All settled!")
            }
            append("Group Invite Code: HK-${summary.group.id}-${summary.group.name.take(4).uppercase(Locale.US)}")
        }
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "Join ${summary.group.name} on Hisab Khata-AI")
            putExtra(Intent.EXTRA_TEXT, shareText)
        }
        runCatching {
            context.startActivity(Intent.createChooser(sendIntent, "Share Group Invite"))
        }
    }

    val myNetDues = remember(summary) { currentUserNetBalance(summary) }

    val filteredExpenses = remember(summary.expenses, expenseSearchQuery, historyFilter) {
        val q = expenseSearchQuery.trim().lowercase(Locale.getDefault())
        summary.expenses.filter { item ->
            val matchesFilter = when (historyFilter) {
                GroupHistoryFilter.ALL -> true
                GroupHistoryFilter.EXPENSES -> !item.expense.isSettlement
                GroupHistoryFilter.SETTLEMENTS -> item.expense.isSettlement
            }
            if (!matchesFilter) return@filter false
            if (q.isEmpty()) return@filter true
            item.expense.title.lowercase(Locale.getDefault()).contains(q) ||
                item.paidByName.lowercase(Locale.getDefault()).contains(q) ||
                item.expense.categoryName.lowercase(Locale.getDefault()).contains(q)
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(tokens.canvas),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 116.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Group Detail Top Header: Photo/Icon, Name, Search, Add People, More Options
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
                            .background(tokens.accentChipBg),
                        contentAlignment = Alignment.Center
                    ) {
                        if (summary.group.photoUri.isNotBlank()) {
                            AsyncImage(
                                model = summary.group.photoUri,
                                contentDescription = summary.group.name,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Icon(
                                imageVector = categoryIconFor(summary.group.iconName),
                                contentDescription = summary.group.name,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = summary.group.name,
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (summary.group.description.isNotBlank()) {
                                "${summary.members.size} members • ${summary.group.description}"
                            } else {
                                "${summary.members.size} members"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = {
                            showSearchBar = !showSearchBar
                            if (!showSearchBar) expenseSearchQuery = ""
                        },
                        modifier = Modifier.testTag("group_detail_search_toggle")
                    ) {
                        Icon(
                            imageVector = if (showSearchBar) Icons.Filled.Close else Icons.Filled.Search,
                            contentDescription = "Search group expenses"
                        )
                    }
                    IconButton(
                        onClick = { showAddMemberDialog = true },
                        modifier = Modifier.testTag("group_detail_add_people_icon")
                    ) {
                        Icon(Icons.Filled.PersonAdd, contentDescription = "Add people")
                    }
                    Box {
                        IconButton(
                            onClick = { showOverflowMenu = true },
                            modifier = Modifier.testTag("group_detail_more_menu")
                        ) {
                            Icon(Icons.Filled.MoreVert, contentDescription = "More options")
                        }
                        DropdownMenu(
                            expanded = showOverflowMenu,
                            onDismissRequest = { showOverflowMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Edit Group Details") },
                                leadingIcon = { Icon(Icons.Filled.Edit, contentDescription = null) },
                                onClick = {
                                    showOverflowMenu = false
                                    showEditGroupDialog = true
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Share Join Link") },
                                leadingIcon = { Icon(Icons.Filled.Share, contentDescription = null) },
                                onClick = {
                                    showOverflowMenu = false
                                    shareJoinInvite()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Add from Contacts") },
                                leadingIcon = { Icon(Icons.Filled.Contacts, contentDescription = null) },
                                onClick = {
                                    showOverflowMenu = false
                                    launchAddFromContacts()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Delete Group", color = MaterialTheme.colorScheme.error) },
                                leadingIcon = {
                                    Icon(Icons.Filled.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                                },
                                onClick = {
                                    showOverflowMenu = false
                                    showDeleteGroupConfirm = true
                                }
                            )
                        }
                    }
                }
            }
        }

        if (showSearchBar) {
            item {
                OutlinedTextField(
                    value = expenseSearchQuery,
                    onValueChange = { expenseSearchQuery = it },
                    placeholder = { Text("Search expenses, payers, categories...") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("group_detail_search_input")
                )
            }
        }

        if (!contactFeedback.isNullOrBlank()) {
            item {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = tokens.accentChipBg,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = contactFeedback!!,
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = { contactFeedback = null }, modifier = Modifier.size(24.dp)) {
                            Icon(Icons.Filled.Close, contentDescription = "Dismiss", modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }

        // 2. Group Summary Card: Total Spent + Group Dues + Action Strip
        item {
            RupeeFlowCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 22.dp, contentPadding = 16.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(16.dp),
                        color = tokens.pill
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = "TOTAL SPENT",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = CurrencyFormatter.format(summary.totalGroupExpense, currency),
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    val (duesBg, duesFg, duesLabel, duesVal) = when {
                        myNetDues > 0.005 -> listOf(
                            tokens.mintSoftSurface,
                            tokens.positive,
                            "GROUP DUES • YOU GET",
                            CurrencyFormatter.format(myNetDues, currency)
                        )
                        myNetDues < -0.005 -> listOf(
                            tokens.negativeSoft,
                            tokens.negative,
                            "GROUP DUES • YOU PAY",
                            CurrencyFormatter.format(abs(myNetDues), currency)
                        )
                        else -> listOf(
                            tokens.accentSoft,
                            MaterialTheme.colorScheme.primary,
                            "GROUP DUES",
                            "Settled ✓"
                        )
                    }

                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(16.dp),
                        color = duesBg as androidx.compose.ui.graphics.Color
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = duesLabel as String,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = duesFg as androidx.compose.ui.graphics.Color,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = duesVal as String,
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                                color = duesFg,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))

                // Quick Group Actions: Share Join Link | Add from Contacts
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { shareJoinInvite() },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 44.dp)
                            .testTag("group_share_join_link_button")
                    ) {
                        Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Share Join Link", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    OutlinedButton(
                        onClick = { launchAddFromContacts() },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 44.dp)
                            .testTag("group_add_from_contacts_button")
                    ) {
                        Icon(Icons.Filled.Contacts, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("From Contacts", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }

                Spacer(Modifier.height(10.dp))

                Button(
                    onClick = onRequestAddExpense,
                    enabled = summary.members.isNotEmpty(),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("add_group_expense_button")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Add an Expense", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                }
            }
        }

        // 3. Member Balances Card
        item {
            RupeeFlowCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 20.dp, contentPadding = 16.dp) {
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
                        Text("Add People")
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
                                        text = if (mb.member.isCurrentUser) "${mb.member.name} (You)" else mb.member.name,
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

        // 4. Simplified Settlement Plan Card (Supports Full & Partial Settlement)
        item {
            RupeeFlowCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 20.dp, contentPadding = 16.dp) {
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
                                color = tokens.accentSoft,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)),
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
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    Button(
                                        onClick = { confirmingSettlement = s },
                                        shape = CircleShape,
                                        modifier = Modifier.testTag("settle_up_${s.fromMember.id}_${s.toMember.id}")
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

        // 5. Expenses & Settlement History Header + Filter Chips
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "History (${filteredExpenses.size})",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onBackground
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(GroupHistoryFilter.entries) { filterOpt ->
                        FilterChip(
                            selected = historyFilter == filterOpt,
                            onClick = { historyFilter = filterOpt },
                            label = { Text(filterOpt.label) }
                        )
                    }
                }
            }
        }

        if (filteredExpenses.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Filled.ReceiptLong,
                    title = if (summary.expenses.isEmpty()) "No group expenses yet" else "No matching entries",
                    subtitle = "Tap + or Add an Expense to split a bill equally, by custom amounts, or by percentages.",
                    actionLabel = "Add Group Expense",
                    onAction = onRequestAddExpense
                )
            }
        } else {
            items(filteredExpenses, key = { it.expense.id }) { item ->
                val exp = item.expense
                val methodLabel = GroupSplitMethod.entries.firstOrNull { it.name == exp.splitMethod }?.label ?: exp.splitMethod
                RupeeFlowCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            if (!exp.isSettlement) {
                                onRequestEditExpense(item)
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
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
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
                                        onClick = { onRequestEditExpense(item) },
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

    // Full or Partial Group Settlement Dialog
    confirmingSettlement?.let { s ->
        var settleAmountText by remember(s) {
            mutableStateOf(
                if (s.amount % 1.0 == 0.0) s.amount.toLong().toString()
                else String.format(Locale.US, "%.2f", s.amount)
            )
        }
        var settleNote by remember(s) { mutableStateOf("") }
        val enteredAmt = settleAmountText.toDoubleOrNull() ?: 0.0
        val isPartial = enteredAmt > 0.0 && enteredAmt < s.amount - 0.01
        val isValidAmount = enteredAmt > 0.0 && enteredAmt <= s.amount + 0.01

        AlertDialog(
            onDismissRequest = { confirmingSettlement = null },
            title = { Text("Record Group Settlement") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "${s.fromMember.name} → ${s.toMember.name}",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                    )
                    Text(
                        text = "Due amount: ${CurrencyFormatter.format(s.amount, currency)}. Enter full or partial amount paid:",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = settleAmountText,
                        onValueChange = { raw ->
                            val filtered = raw.filter { it.isDigit() || it == '.' }
                            if (filtered.count { it == '.' } <= 1) settleAmountText = filtered
                        },
                        label = { Text("Settlement Amount (${currency.symbol})") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        isError = settleAmountText.isNotEmpty() && !isValidAmount,
                        supportingText = {
                            if (enteredAmt > s.amount + 0.01) {
                                Text("Cannot exceed ${CurrencyFormatter.format(s.amount, currency)}")
                            } else if (isPartial) {
                                val rem = UdharAndGroupCalculator.round2(s.amount - enteredAmt)
                                Text("Partial settlement • Remaining due: ${CurrencyFormatter.format(rem, currency)}")
                            } else if (isValidAmount) {
                                Text("Full settlement")
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("group_settlement_amount_input")
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = abs(enteredAmt - s.amount) <= 0.01,
                            onClick = {
                                settleAmountText = if (s.amount % 1.0 == 0.0) s.amount.toLong().toString()
                                else String.format(Locale.US, "%.2f", s.amount)
                            },
                            label = { Text("Full (${CurrencyFormatter.formatCompact(s.amount, currency)})") }
                        )
                        val half = UdharAndGroupCalculator.round2(s.amount / 2.0)
                        if (half >= 1.0) {
                            FilterChip(
                                selected = abs(enteredAmt - half) <= 0.01,
                                onClick = {
                                    settleAmountText = if (half % 1.0 == 0.0) half.toLong().toString()
                                    else String.format(Locale.US, "%.2f", half)
                                },
                                label = { Text("Half (${CurrencyFormatter.formatCompact(half, currency)})") }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = settleNote,
                        onValueChange = { settleNote = it },
                        label = { Text("Note (Optional, e.g. UPI / Cash)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val finalAmt = UdharAndGroupCalculator.round2(enteredAmt.coerceAtMost(s.amount))
                        val labelPrefix = if (isPartial) "Partial Settlement" else "Settlement"
                        val titleSuffix = if (settleNote.trim().isNotEmpty()) " (${settleNote.trim()})" else ""
                        val settlementExpense = GroupExpenseEntity(
                            groupId = summary.group.id,
                            title = "$labelPrefix: ${s.fromMember.name} → ${s.toMember.name}$titleSuffix",
                            amount = finalAmt,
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
                                shareAmount = finalAmt,
                                percentage = 100.0
                            )
                        )
                        onSaveExpense(settlementExpense, settlementSplit)
                        confirmingSettlement = null
                    },
                    enabled = isValidAmount,
                    modifier = Modifier.testTag("confirm_group_settlement_button")
                ) { Text(if (isPartial) "Record Partial" else "Confirm Settle") }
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
    val context = LocalContext.current
    val tokens = RupeeFlowThemeTokens.colors
    var name by remember { mutableStateOf(existingGroup?.name ?: "") }
    var description by remember { mutableStateOf(existingGroup?.description ?: "") }
    var iconName by remember { mutableStateOf(existingGroup?.iconName ?: "Groups") }
    var photoUri by remember { mutableStateOf(existingGroup?.photoUri ?: "") }

    var draftMembers by remember {
        mutableStateOf(
            if (existingGroup == null) {
                listOf(GroupMemberEntity(groupId = 0L, name = currentUserName, isCurrentUser = true))
            } else emptyList()
        )
    }
    var manualMemberName by remember { mutableStateOf("") }
    var manualMemberPhone by remember { mutableStateOf("") }

    val groupPhotoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) photoUri = uri.toString()
    }

    val contactPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val uri = result.data?.data ?: return@rememberLauncherForActivityResult
            val parsed = extractContactNameAndPhone(context, uri)
            if (parsed != null && parsed.first.isNotBlank()) {
                val exists = draftMembers.any { it.name.equals(parsed.first, ignoreCase = true) }
                if (!exists) {
                    draftMembers = draftMembers + GroupMemberEntity(
                        groupId = 0L,
                        name = parsed.first,
                        phoneNumber = parsed.second
                    )
                }
            }
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            val intent = Intent(Intent.ACTION_PICK, ContactsContract.CommonDataKinds.Phone.CONTENT_URI)
            contactPickerLauncher.launch(intent)
        }
    }

    fun pickPhoneContact() {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_CONTACTS
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            val intent = Intent(Intent.ACTION_PICK, ContactsContract.CommonDataKinds.Phone.CONTENT_URI)
            contactPickerLauncher.launch(intent)
        } else {
            permissionLauncher.launch(Manifest.permission.READ_CONTACTS)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existingGroup == null) "Create New Group" else "Edit Group") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Optional Group Photo Picker
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .background(tokens.accentChipBg)
                            .clickable {
                                groupPhotoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        if (photoUri.isNotBlank()) {
                            AsyncImage(
                                model = photoUri,
                                contentDescription = "Group photo",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Icon(
                                imageVector = categoryIconFor(iconName),
                                contentDescription = "Group icon",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                groupPhotoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            shape = CircleShape
                        ) {
                            Icon(Icons.Filled.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (photoUri.isBlank()) "Group Photo" else "Change")
                        }
                        if (photoUri.isNotBlank()) {
                            TextButton(onClick = { photoUri = "" }) { Text("Remove") }
                        }
                    }
                }

                // Quick Templates (only when creating a new group)
                if (existingGroup == null) {
                    Text("Quick Templates", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(GROUP_TEMPLATES) { (tplName, tplIcon) ->
                            FilterChip(
                                selected = name.equals(tplName, ignoreCase = true),
                                onClick = {
                                    name = tplName
                                    iconName = tplIcon
                                },
                                label = { Text(tplName) }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Group Name *") },
                    placeholder = { Text("e.g., Goa Trip, Flatmates, Office Party") },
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
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Members (${draftMembers.size})", style = MaterialTheme.typography.labelMedium)
                        TextButton(onClick = { pickPhoneContact() }) {
                            Icon(Icons.Filled.Contacts, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Phone Contacts")
                        }
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        draftMembers.forEachIndexed { idx, m ->
                            Surface(
                                shape = CircleShape,
                                color = tokens.accentChipBg,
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
                        Text("Tap to add from Friends", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
                            photoUri = photoUri,
                            description = description.trim()
                        ) ?: ExpenseGroupEntity(
                            name = trimmed,
                            iconName = iconName,
                            photoUri = photoUri,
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
internal fun AddSingleGroupMemberDialog(
    groupId: Long,
    existingContacts: List<UdharContactEntity>,
    existingMemberNames: Set<String>,
    onAdd: (GroupMemberEntity) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }

    val contactPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val uri = result.data?.data ?: return@rememberLauncherForActivityResult
            val parsed = extractContactNameAndPhone(context, uri)
            if (parsed != null) {
                if (parsed.first.isNotBlank()) name = parsed.first
                if (parsed.second.isNotBlank()) phone = parsed.second
            }
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            val intent = Intent(Intent.ACTION_PICK, ContactsContract.CommonDataKinds.Phone.CONTENT_URI)
            contactPickerLauncher.launch(intent)
        }
    }

    fun pickPhoneContact() {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_CONTACTS
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            val intent = Intent(Intent.ACTION_PICK, ContactsContract.CommonDataKinds.Phone.CONTENT_URI)
            contactPickerLauncher.launch(intent)
        } else {
            permissionLauncher.launch(Manifest.permission.READ_CONTACTS)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Group Member") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = { pickPhoneContact() },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.Contacts, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Import from Phone Contacts")
                }

                val availableContacts = existingContacts.filter { it.name.lowercase() !in existingMemberNames }
                if (availableContacts.isNotEmpty()) {
                    Text("Pick from Friends", style = MaterialTheme.typography.labelMedium)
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
                    val trimmed = name.trim()
                    if (trimmed.isNotEmpty()) {
                        onAdd(GroupMemberEntity(groupId = groupId, name = trimmed, phoneNumber = phone.trim()))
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
