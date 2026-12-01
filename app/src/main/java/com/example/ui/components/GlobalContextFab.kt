package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.RupeeFlowThemeTokens

/**
 * Screen context driving the single reusable Global Context-Aware Floating Action Button (+).
 */
enum class GlobalFabContext(val contentDescription: String) {
    HOME("Quick actions: Expense, Income, or Len-Den"),
    EXPENSE("Add Expense"),
    INCOME("Add Income"),
    FRIENDS("Add Friend or Len-Den Transaction"),
    FRIEND_DETAIL("Add Len-Den Transaction"),
    GROUPS("Create New Group"),
    GROUP_DETAIL("Add Group Expense"),
    MORE("Quick actions"),
    LEDGER("Add transaction to Ledger"),
    HIDDEN("Hidden")
}

/**
 * Single reusable, globally managed, context-aware circular Orange (+) Floating Action Button.
 * Automatically adapts its action based on the currently active screen and smoothly hides when
 * forms or dialogs are displayed.
 */
@Composable
fun GlobalContextFab(
    context: GlobalFabContext,
    visible: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = visible && context != GlobalFabContext.HIDDEN,
        enter = fadeIn() + scaleIn(
            initialScale = 0.78f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMedium
            )
        ),
        exit = fadeOut() + scaleOut(targetScale = 0.78f),
        modifier = modifier
    ) {
        FloatingActionButton(
            onClick = onClick,
            shape = CircleShape,
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            elevation = FloatingActionButtonDefaults.elevation(
                defaultElevation = 7.dp,
                pressedElevation = 11.dp
            ),
            modifier = Modifier
                .size(60.dp)
                .testTag("global_context_fab")
        ) {
            Icon(
                imageVector = Icons.Filled.Add,
                contentDescription = context.contentDescription,
                modifier = Modifier.size(30.dp)
            )
        }
    }
}

/**
 * Home Screen Quick-Action Sheet opened by the Global (+) Button:
 * - Add Expense
 * - Add Income
 * - Add Len-Den Transaction
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeQuickActionSheet(
    onAddExpense: () -> Unit,
    onAddIncome: () -> Unit,
    onAddLenDen: () -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = RupeeFlowThemeTokens.colors
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = tokens.card
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Quick Add",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Choose a transaction to record",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 4.dp)
            )

            QuickActionOptionRow(
                icon = Icons.Filled.ArrowUpward,
                iconBg = tokens.negativeSoft,
                iconTint = tokens.negative,
                title = "Add Expense",
                subtitle = "Log spending, scan receipt, or speak via Voice AI",
                testTag = "home_fab_add_expense",
                onClick = {
                    onDismiss()
                    onAddExpense()
                }
            )

            QuickActionOptionRow(
                icon = Icons.Filled.ArrowDownward,
                iconBg = tokens.mintChipBg,
                iconTint = tokens.positive,
                title = "Add Income",
                subtitle = "Record salary, business, freelance, or other earnings",
                testTag = "home_fab_add_income",
                onClick = {
                    onDismiss()
                    onAddIncome()
                }
            )

            QuickActionOptionRow(
                icon = Icons.Filled.People,
                iconBg = tokens.accentChipBg,
                iconTint = MaterialTheme.colorScheme.primary,
                title = "Add Len-Den Transaction",
                subtitle = "Money lent, borrowed, or received with friends",
                testTag = "home_fab_add_lenden",
                onClick = {
                    onDismiss()
                    onAddLenDen()
                }
            )
        }
    }
}

/**
 * Len-Den / Friends Screen Quick-Action Sheet opened by the Global (+) Button:
 * - Add Friend
 * - Add Len-Den Transaction
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FriendsQuickActionSheet(
    onAddFriend: () -> Unit,
    onAddLenDen: () -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = RupeeFlowThemeTokens.colors
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = tokens.card
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Len-Den Quick Actions",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Manage friends and personal money exchanges",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 4.dp)
            )

            QuickActionOptionRow(
                icon = Icons.Filled.PersonAdd,
                iconBg = tokens.accentChipBg,
                iconTint = MaterialTheme.colorScheme.primary,
                title = "Add Friend",
                subtitle = "Create a new friend manually or import from contacts",
                testTag = "friends_fab_add_friend",
                onClick = {
                    onDismiss()
                    onAddFriend()
                }
            )

            QuickActionOptionRow(
                icon = Icons.Filled.People,
                iconBg = tokens.mintChipBg,
                iconTint = tokens.positive,
                title = "Add Len-Den Transaction",
                subtitle = "Record money given, received, or paid on behalf",
                testTag = "friends_fab_add_lenden",
                onClick = {
                    onDismiss()
                    onAddLenDen()
                }
            )
        }
    }
}

/**
 * More / Ledger Screen Quick-Action Sheet opened by the Global (+) Button.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MoreQuickActionSheet(
    onAddExpense: () -> Unit,
    onAddIncome: () -> Unit,
    onAddLenDen: () -> Unit,
    onCreateGroup: () -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = RupeeFlowThemeTokens.colors
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = tokens.card
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Quick Actions",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )

            QuickActionOptionRow(
                icon = Icons.Filled.ArrowUpward,
                iconBg = tokens.negativeSoft,
                iconTint = tokens.negative,
                title = "Add Expense",
                subtitle = "Record a new personal expense",
                testTag = "more_fab_add_expense",
                onClick = {
                    onDismiss()
                    onAddExpense()
                }
            )

            QuickActionOptionRow(
                icon = Icons.Filled.ArrowDownward,
                iconBg = tokens.mintChipBg,
                iconTint = tokens.positive,
                title = "Add Income",
                subtitle = "Record a new income entry",
                testTag = "more_fab_add_income",
                onClick = {
                    onDismiss()
                    onAddIncome()
                }
            )

            QuickActionOptionRow(
                icon = Icons.Filled.People,
                iconBg = tokens.accentChipBg,
                iconTint = MaterialTheme.colorScheme.primary,
                title = "Add Len-Den Transaction",
                subtitle = "Log friend-wise Len-Den entry",
                testTag = "more_fab_add_lenden",
                onClick = {
                    onDismiss()
                    onAddLenDen()
                }
            )

            QuickActionOptionRow(
                icon = Icons.Filled.Groups,
                iconBg = tokens.pill,
                iconTint = MaterialTheme.colorScheme.onSurface,
                title = "Create New Group",
                subtitle = "Start a shared trip, flat, or party bill group",
                testTag = "more_fab_create_group",
                onClick = {
                    onDismiss()
                    onCreateGroup()
                }
            )
        }
    }
}

@Composable
private fun QuickActionOptionRow(
    icon: ImageVector,
    iconBg: Color,
    iconTint: Color,
    title: String,
    subtitle: String,
    testTag: String,
    onClick: () -> Unit
) {
    val tokens = RupeeFlowThemeTokens.colors
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 56.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable { onClick() }
            .testTag(testTag),
        shape = RoundedCornerShape(18.dp),
        color = tokens.pill
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(iconBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(21.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
