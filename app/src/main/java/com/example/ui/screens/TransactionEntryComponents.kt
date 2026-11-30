package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.CategoryEntity
import com.example.data.model.CurrencyOption
import com.example.data.model.PaymentMethod
import com.example.ui.components.RupeeFlowCard
import com.example.ui.components.categoryIconFor
import com.example.ui.components.paymentMethodIconFor
import com.example.ui.theme.RupeeFlowThemeTokens
import com.example.util.CategorySuggestionResult
import com.example.util.CurrencyFormatter
import com.example.util.DateUtils
import com.example.viewmodel.AccountSummary

/**
 * Clean, single-heading top app bar for Add Expense, Add Income, and Transfer Money screens.
 * Eliminates duplicate titles and confusing type-switcher buttons.
 */
@Composable
fun EntryScreenTopBar(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = RupeeFlowThemeTokens.colors
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Surface(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .clickable { onBack() }
                .testTag("entry_back_button"),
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

        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.testTag("entry_screen_title")
        )

        Surface(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .clickable { onBack() }
                .testTag("entry_close_button"),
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

/**
 * Prominent top Amount Card matching the RupeeFlow / Hisab Khata-AI design language.
 */
@Composable
fun ProminentAmountCard(
    label: String,
    amountText: String,
    onAmountChange: (String) -> Unit,
    currency: CurrencyOption,
    statusChipText: String? = null,
    statusChipPositive: Boolean = true,
    quickAmounts: List<Int> = listOf(50, 100, 500, 1000),
    modifier: Modifier = Modifier
) {
    val tokens = RupeeFlowThemeTokens.colors
    RupeeFlowCard(modifier = modifier.fillMaxWidth(), contentPadding = 18.dp) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (statusChipText != null) {
                Surface(
                    shape = CircleShape,
                    color = if (statusChipPositive) tokens.mintSoftSurface else tokens.negativeSoft
                ) {
                    Text(
                        text = statusChipText,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = if (statusChipPositive) tokens.positive else tokens.negative,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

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
                        onAmountChange(filtered)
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

        Spacer(modifier = Modifier.height(16.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            quickAmounts.forEach { delta ->
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 40.dp)
                        .clip(CircleShape)
                        .clickable {
                            val current = amountText.toDoubleOrNull() ?: 0.0
                            val next = current + delta
                            val formatted = if (next % 1.0 == 0.0) next.toLong().toString() else next.toString()
                            onAmountChange(formatted)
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
                            text = "+${currency.symbol}${if (delta >= 1000) "1,000" else delta}",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}

/**
 * Compact Smart Category Suggestion block:
 * - Prominently displays the selected / recommended category with emerald checkmark.
 * - Shows 2-3 relevant alternative categories as clean chips.
 * - Offers "View All Categories" button that opens the searchable modal picker.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SmartCategorySuggestionSection(
    selectedCategory: CategoryEntity?,
    selectedSubcategory: String,
    suggestion: CategorySuggestionResult,
    onSelectCategory: (CategoryEntity) -> Unit,
    onSelectSubcategory: (String) -> Unit,
    onOpenAllCategories: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = RupeeFlowThemeTokens.colors
    val isRecommendedSelected = selectedCategory != null &&
        suggestion.recommended != null &&
        selectedCategory.id == suggestion.recommended.id

    RupeeFlowCard(modifier = modifier.fillMaxWidth(), cornerRadius = 20.dp, contentPadding = 16.dp) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (suggestion.hasConfidentMatch) {
                    Icon(
                        imageVector = Icons.Filled.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Text(
                    text = if (suggestion.hasConfidentMatch) "Suggested Category" else "Category",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Text(
                text = "View All Categories",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { onOpenAllCategories() }
                    .padding(horizontal = 6.dp, vertical = 4.dp)
                    .testTag("view_all_categories_button")
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Primary Selected / Recommended Category Card
        selectedCategory?.let { cat ->
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .clickable { onOpenAllCategories() }
                    .testTag("selected_category_card"),
                shape = RoundedCornerShape(16.dp),
                color = tokens.mintSoftSurface,
                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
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
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(tokens.mintAccent),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = categoryIconFor(cat.iconName),
                                contentDescription = cat.name,
                                tint = Color(0xFF003D23),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column {
                            Text(
                                text = cat.name,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val subtitle = when {
                                isRecommendedSelected && suggestion.matchReason != null -> suggestion.matchReason
                                else -> "Tap to change category"
                            }
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = "Selected",
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }

        // 2-3 Relevant Alternative Category Chips
        val alternativesToShow = remember(suggestion, selectedCategory) {
            buildList {
                if (!isRecommendedSelected && suggestion.recommended != null) {
                    add(suggestion.recommended)
                }
                suggestion.alternatives.forEach { alt ->
                    if (alt.id != selectedCategory?.id && none { it.id == alt.id }) {
                        add(alt)
                    }
                }
            }.take(3)
        }

        if (alternativesToShow.isNotEmpty()) {
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "Other Suggestions",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(6.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                alternativesToShow.forEach { alt ->
                    Surface(
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable { onSelectCategory(alt) }
                            .testTag("alt_category_${alt.id}"),
                        shape = CircleShape,
                        color = tokens.pill,
                        border = BorderStroke(1.dp, tokens.border.copy(alpha = 0.6f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = categoryIconFor(alt.iconName),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = alt.name,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }

        // Optional Subcategory pills for selected category
        val subcats = selectedCategory?.subcategoryList().orEmpty()
        if (subcats.isNotEmpty()) {
            Spacer(modifier = Modifier.height(10.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(subcats) { sub ->
                    FilterChip(
                        selected = selectedSubcategory == sub,
                        onClick = { onSelectSubcategory(if (selectedSubcategory == sub) "" else sub) },
                        label = { Text(sub) }
                    )
                }
            }
        }
    }
}

/**
 * Searchable full category picker BottomSheet with custom category creation.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AllCategoriesBottomSheet(
    title: String,
    categories: List<CategoryEntity>,
    selectedCategoryId: Long?,
    onSelectCategory: (CategoryEntity) -> Unit,
    onCreateCustomCategory: () -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = RupeeFlowThemeTokens.colors
    var searchQuery by remember { mutableStateOf("") }

    val filtered = remember(categories, searchQuery) {
        val q = searchQuery.trim()
        if (q.isEmpty()) categories
        else categories.filter {
            it.name.contains(q, ignoreCase = true) ||
                it.subcategoriesCsv.contains(q, ignoreCase = true)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = tokens.card
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                TextButton(
                    onClick = {
                        onDismiss()
                        onCreateCustomCategory()
                    },
                    modifier = Modifier.testTag("sheet_create_custom_category")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Custom")
                }
            }

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search categories...") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("category_search_input")
            )

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 380.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(filtered, key = { it.id }) { cat ->
                    val isSelected = cat.id == selectedCategoryId
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                onSelectCategory(cat)
                                onDismiss()
                            }
                            .testTag("sheet_category_item_${cat.id}"),
                        shape = RoundedCornerShape(14.dp),
                        color = if (isSelected) tokens.mintSoftSurface else tokens.pill
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 11.dp),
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
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(if (isSelected) tokens.mintAccent else tokens.card),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = categoryIconFor(cat.iconName),
                                        contentDescription = cat.name,
                                        tint = if (isSelected) Color(0xFF003D23) else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Column {
                                    Text(
                                        text = cat.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    if (cat.subcategoriesCsv.isNotBlank()) {
                                        Text(
                                            text = cat.subcategoriesCsv,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Filled.Check,
                                    contentDescription = "Selected",
                                    tint = MaterialTheme.colorScheme.primary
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
fun CompactDateRow(
    dateMillis: Long,
    datePattern: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = RupeeFlowThemeTokens.colors
    val isToday = DateUtils.isSameDay(dateMillis, System.currentTimeMillis())
    val formatted = DateUtils.formatDate(dateMillis, datePattern)
    val label = if (isToday) "Today, $formatted" else formatted

    RupeeFlowCard(
        modifier = modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .testTag("date_picker_row"),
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
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(tokens.pill),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.CalendarMonth,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(19.dp)
                    )
                }
                Column {
                    Text(
                        text = "Date",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = label,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
            Icon(
                imageVector = Icons.Filled.Edit,
                contentDescription = "Change date",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(17.dp)
            )
        }
    }
}

@Composable
fun AccountDropdownField(
    label: String,
    accounts: List<AccountSummary>,
    selectedAccountId: Long?,
    currency: CurrencyOption,
    onSelect: (Long) -> Unit,
    modifier: Modifier = Modifier,
    highlightMint: Boolean = false
) {
    val tokens = RupeeFlowThemeTokens.colors
    var expanded by remember { mutableStateOf(false) }
    val selected = accounts.firstOrNull { it.account.id == selectedAccountId }

    Box(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(if (highlightMint) tokens.mintSoftSurface else tokens.pill)
                .clickable { expanded = true }
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (highlightMint) tokens.positive else MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = selected?.let {
                        "${it.account.name} (${CurrencyFormatter.format(it.currentBalance, currency)})"
                    } ?: "Select Account",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.Filled.KeyboardArrowDown,
                contentDescription = "Select $label",
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            accounts.forEach { acc ->
                DropdownMenuItem(
                    text = {
                        Text("${acc.account.name} • ${CurrencyFormatter.format(acc.currentBalance, currency)}")
                    },
                    onClick = {
                        onSelect(acc.account.id)
                        expanded = false
                    }
                )
            }
        }
    }
}

@Composable
fun PaymentModeChipsRow(
    selectedMethod: PaymentMethod,
    onSelect: (PaymentMethod) -> Unit
) {
    val tokens = RupeeFlowThemeTokens.colors
    val options = remember(selectedMethod) {
        if (selectedMethod in PaymentMethod.standardOptions) PaymentMethod.standardOptions
        else PaymentMethod.standardOptions + selectedMethod
    }
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(options) { method ->
            val selected = selectedMethod == method
            Surface(
                modifier = Modifier
                    .defaultMinSize(minHeight = 42.dp)
                    .clip(CircleShape)
                    .clickable { onSelect(method) }
                    .testTag("payment_mode_${method.name.lowercase()}"),
                shape = CircleShape,
                color = if (selected) MaterialTheme.colorScheme.primary else tokens.card,
                border = BorderStroke(
                    1.dp,
                    if (selected) MaterialTheme.colorScheme.primary else tokens.border
                )
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = paymentMethodIconFor(method),
                        contentDescription = null,
                        tint = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = method.shortLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                    )
                    if (selected) {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Clean Quick Transaction Menu opened from the large floating (+) button.
 * Offers 6 clear actions: Expense, Income, and 4 Udhar Khata actions.
 * Transfer Money is intentionally removed for simplicity.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEntryChooserSheet(
    onAddExpense: () -> Unit,
    onAddIncome: () -> Unit,
    onAddUdharLent: () -> Unit,
    onAddUdharBorrowed: () -> Unit,
    onRecordPaymentReceived: () -> Unit,
    onRecordPaymentGiven: () -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = RupeeFlowThemeTokens.colors
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = tokens.card
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Column(modifier = Modifier.padding(bottom = 4.dp)) {
                    Text(
                        text = "Quick Transaction",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Choose what you want to record",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            item {
                ChooserOptionRow(
                    icon = Icons.Filled.ArrowUpward,
                    iconBg = tokens.negativeSoft,
                    iconTint = tokens.negative,
                    title = "Add Expense",
                    subtitle = "Record daily spending, bills, Voice AI or Receipt Scan",
                    testTag = "chooser_add_expense",
                    onClick = {
                        onDismiss()
                        onAddExpense()
                    }
                )
            }

            item {
                ChooserOptionRow(
                    icon = Icons.Filled.ArrowDownward,
                    iconBg = tokens.mintChipBg,
                    iconTint = tokens.positive,
                    title = "Add Income",
                    subtitle = "Record salary, business, freelance or other earnings",
                    testTag = "chooser_add_income",
                    onClick = {
                        onDismiss()
                        onAddIncome()
                    }
                )
            }

            item {
                Text(
                    text = "UDHAR KHATA (LEN-DEN)",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 6.dp, start = 4.dp)
                )
            }

            item {
                ChooserOptionRow(
                    icon = Icons.Filled.ArrowUpward,
                    iconBg = tokens.mintSoftSurface,
                    iconTint = tokens.positive,
                    title = "Add Udhar / Lent Money",
                    subtitle = "You gave money to someone (You will get it back)",
                    testTag = "chooser_udhar_lent",
                    onClick = {
                        onDismiss()
                        onAddUdharLent()
                    }
                )
            }

            item {
                ChooserOptionRow(
                    icon = Icons.Filled.ArrowDownward,
                    iconBg = tokens.negativeSoft,
                    iconTint = tokens.negative,
                    title = "Add Borrowed Money",
                    subtitle = "You took money from someone (You need to repay)",
                    testTag = "chooser_udhar_borrowed",
                    onClick = {
                        onDismiss()
                        onAddUdharBorrowed()
                    }
                )
            }

            item {
                ChooserOptionRow(
                    icon = Icons.Filled.Check,
                    iconBg = tokens.mintChipBg,
                    iconTint = tokens.positive,
                    title = "Record Payment Received",
                    subtitle = "Someone returned full or partial lent money",
                    testTag = "chooser_payment_received",
                    onClick = {
                        onDismiss()
                        onRecordPaymentReceived()
                    }
                )
            }

            item {
                ChooserOptionRow(
                    icon = Icons.Filled.Check,
                    iconBg = tokens.warningSoft,
                    iconTint = tokens.warning,
                    title = "Record Payment Given",
                    subtitle = "You repaid full or partial borrowed money",
                    testTag = "chooser_payment_given",
                    onClick = {
                        onDismiss()
                        onRecordPaymentGiven()
                    }
                )
            }
        }
    }
}

@Composable
private fun ChooserOptionRow(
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
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(iconBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(20.dp))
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
