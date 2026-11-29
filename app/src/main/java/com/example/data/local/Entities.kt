package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "accounts")
data class AccountEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val type: String, // AccountType.name
    val openingBalance: Double = 0.0,
    val colorHex: Long = 0xFF006B3E,
    val iconName: String = "AccountBalanceWallet",
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val type: String, // TransactionType.EXPENSE.name or INCOME.name
    val subcategoriesCsv: String = "",
    val iconName: String = "Category",
    val colorHex: Long = 0xFF006B3E,
    val isDefault: Boolean = false
) {
    fun subcategoryList(): List<String> =
        subcategoriesCsv.split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
}

@Entity(tableName = "transactions")
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val amount: Double,
    val type: String, // EXPENSE, INCOME, TRANSFER
    val dateMillis: Long,
    val categoryId: Long? = null,
    val subcategory: String = "",
    val accountId: Long,
    val toAccountId: Long? = null, // Non-null only for TRANSFER
    val paymentMethod: String = "UPI", // PaymentMethod.name
    val source: String = "", // Income source or Merchant name
    val notes: String = "",
    val tags: String = "",
    val referenceNumber: String = "",
    val receiptUri: String = "",
    val receiptMimeType: String = "",
    val taxAmount: Double = 0.0,
    val recurringRuleId: Long? = null,
    val recurringPeriodKey: String? = null, // e.g. "rule_12_2026-11" prevents duplicates
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "budgets")
data class BudgetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val categoryId: Long? = null, // null = Overall Spending Limit
    val amountLimit: Double,
    val periodType: String = "MONTHLY", // MONTHLY, WEEKLY, CUSTOM
    val customStartMillis: Long? = null,
    val customEndMillis: Long? = null,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "recurring_rules")
data class RecurringRuleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val amount: Double,
    val type: String, // EXPENSE or INCOME
    val categoryId: Long? = null,
    val subcategory: String = "",
    val accountId: Long,
    val paymentMethod: String = "UPI",
    val frequency: String = "MONTHLY", // DAILY, WEEKLY, MONTHLY, QUARTERLY, YEARLY, CUSTOM_DAYS
    val customIntervalDays: Int = 30,
    val nextDueDateMillis: Long,
    val lastGeneratedDateMillis: Long? = null,
    val notes: String = "",
    val isActive: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "savings_goals")
data class SavingsGoalEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val targetAmount: Double,
    val currentAmount: Double = 0.0,
    val targetDateMillis: Long,
    val iconName: String = "Savings",
    val colorHex: Long = 0xFF006B3E,
    val notes: String = "",
    val isCompleted: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)
