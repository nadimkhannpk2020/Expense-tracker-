package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Apartment
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Celebration
import androidx.compose.material.icons.filled.Chair
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.DirectionsTransit
import androidx.compose.material.icons.filled.Flight
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Laptop
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.ShoppingBasket
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AccountType
import com.example.data.model.PaymentMethod
import com.example.ui.theme.RupeeFlowThemeTokens
import com.example.viewmodel.BudgetAlertLevel

@Composable
fun RupeeFlowBrandMark(
    appTitle: String = "Hisab Khata-AI",
    subtitle: String? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Image(
            painter = painterResource(id = R.drawable.ic_rupeeflow_icon),
            contentDescription = stringResource(id = R.string.cd_brand_logo),
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(11.dp))
        )
        Column {
            Text(
                text = appTitle,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun RupeeFlowCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 24.dp,
    containerColor: Color = RupeeFlowThemeTokens.colors.card,
    contentPadding: Dp = 18.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val tokens = RupeeFlowThemeTokens.colors
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(cornerRadius),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        elevation = CardDefaults.cardElevation(defaultElevation = if (tokens.isDark) 0.dp else 2.dp),
        border = BorderStroke(1.dp, tokens.border.copy(alpha = if (tokens.isDark) 0.7f else 0.55f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(contentPadding),
            content = content
        )
    }
}

@Composable
fun StatusPillBadge(
    level: BudgetAlertLevel,
    modifier: Modifier = Modifier
) {
    val tokens = RupeeFlowThemeTokens.colors
    val (bg, fg) = when (level) {
        BudgetAlertLevel.ON_TRACK -> tokens.mintChipBg to tokens.positive
        BudgetAlertLevel.HALFWAY -> tokens.mintSoftSurface to tokens.positive
        BudgetAlertLevel.WARNING -> tokens.warningSoft to tokens.warning
        BudgetAlertLevel.CRITICAL, BudgetAlertLevel.EXCEEDED -> tokens.negativeSoft to tokens.negative
    }
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = bg
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(fg)
            )
            Text(
                text = level.label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = fg
            )
        }
    }
}

data class SegmentTabItem(
    val id: String,
    val label: String,
    val icon: ImageVector? = null
)

@Composable
fun RupeeFlowSegmentedTabs(
    items: List<SegmentTabItem>,
    selectedId: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = RupeeFlowThemeTokens.colors
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = CircleShape,
        color = tokens.pill
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            items.forEach { item ->
                val selected = item.id == selectedId
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 44.dp)
                        .clip(CircleShape)
                        .clickable { onSelect(item.id) }
                        .testTag("segment_tab_${item.id}"),
                    shape = CircleShape,
                    color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (item.icon != null) {
                            Icon(
                                imageVector = item.icon,
                                contentDescription = null,
                                tint = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                        }
                        Text(
                            text = item.label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun EmptyStateCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val tokens = RupeeFlowThemeTokens.colors
    RupeeFlowCard(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(tokens.mintSoftSurface),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp)
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            if (actionLabel != null && onAction != null) {
                Spacer(modifier = Modifier.height(14.dp))
                Button(
                    onClick = onAction,
                    shape = CircleShape,
                    modifier = Modifier.testTag("empty_state_action")
                ) {
                    Text(actionLabel)
                }
            }
        }
    }
}

@Composable
fun ConfirmDeleteDialog(
    title: String,
    message: String,
    confirmLabel: String = "Delete",
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, style = MaterialTheme.typography.titleLarge) },
        text = { Text(message, style = MaterialTheme.typography.bodyMedium) },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                modifier = Modifier.testTag("confirm_delete_button")
            ) {
                Text(confirmLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RupeeFlowDatePickerDialog(
    initialMillis: Long,
    onDateSelected: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    val state = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    val selected = state.selectedDateMillis ?: initialMillis
                    onDateSelected(selected)
                }
            ) {
                Text("Select")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    ) {
        DatePicker(state = state)
    }
}

fun categoryIconFor(iconName: String): ImageVector = when (iconName) {
    "Restaurant" -> Icons.Filled.Restaurant
    "ShoppingBasket" -> Icons.Filled.ShoppingBasket
    "DirectionsTransit" -> Icons.Filled.DirectionsTransit
    "LocalGasStation" -> Icons.Filled.LocalGasStation
    "ShoppingBag" -> Icons.Filled.ShoppingBag
    "Home" -> Icons.Filled.Home
    "Bolt" -> Icons.Filled.Bolt
    "WaterDrop" -> Icons.Filled.WaterDrop
    "Wifi" -> Icons.Filled.Wifi
    "MedicalServices" -> Icons.Filled.MedicalServices
    "School" -> Icons.Filled.School
    "Movie" -> Icons.Filled.Movie
    "Flight" -> Icons.Filled.Flight
    "AccountBalance" -> Icons.Filled.AccountBalance
    "Shield" -> Icons.Filled.Shield
    "Work" -> Icons.Filled.Work
    "Chair" -> Icons.Filled.Chair
    "Payments" -> Icons.Filled.Payments
    "Storefront" -> Icons.Filled.Storefront
    "Laptop" -> Icons.Filled.Laptop
    "TrendingUp" -> Icons.Filled.TrendingUp
    "Apartment" -> Icons.Filled.Apartment
    "ShowChart" -> Icons.Filled.ShowChart
    "AttachMoney" -> Icons.Filled.AttachMoney
    "AccountBalanceWallet" -> Icons.Filled.AccountBalanceWallet
    "Savings" -> Icons.Filled.Savings
    "Person" -> Icons.Filled.Person
    "Groups" -> Icons.Filled.Groups
    "Celebration" -> Icons.Filled.Celebration
    "MoreHoriz" -> Icons.Filled.MoreHoriz
    else -> Icons.Filled.Category
}

fun accountIconFor(type: String): ImageVector = when (AccountType.entries.firstOrNull { it.name == type }) {
    AccountType.CASH -> Icons.Filled.Payments
    AccountType.SAVINGS_BANK, AccountType.CURRENT_ACCOUNT -> Icons.Filled.AccountBalance
    AccountType.CREDIT_CARD, AccountType.DEBIT_CARD -> Icons.Filled.CreditCard
    AccountType.UPI -> Icons.Filled.QrCode2
    AccountType.DIGITAL_WALLET -> Icons.Filled.AccountBalanceWallet
    else -> Icons.Filled.AccountBalanceWallet
}

fun paymentMethodIconFor(method: PaymentMethod): ImageVector = when (method) {
    PaymentMethod.UPI -> Icons.Filled.QrCode2
    PaymentMethod.CASH -> Icons.Filled.Payments
    PaymentMethod.BANK_TRANSFER, PaymentMethod.NET_BANKING -> Icons.Filled.AccountBalance
    PaymentMethod.CARD, PaymentMethod.CREDIT_CARD, PaymentMethod.DEBIT_CARD -> Icons.Filled.CreditCard
    PaymentMethod.CHEQUE -> Icons.Filled.Receipt
    PaymentMethod.DIGITAL_WALLET -> Icons.Filled.AccountBalanceWallet
    PaymentMethod.OTHER -> Icons.Filled.MoreHoriz
}
