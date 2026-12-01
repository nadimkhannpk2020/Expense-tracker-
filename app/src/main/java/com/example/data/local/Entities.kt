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
    val type: String, // EXPENSE, INCOME
    val dateMillis: Long,
    val categoryId: Long? = null,
    val subcategory: String = "",
    val accountId: Long,
    val toAccountId: Long? = null,
    val paymentMethod: String = "UPI", // PaymentMethod.name
    val source: String = "", // Income source / Payer or Merchant name
    val notes: String = "",
    val tags: String = "",
    val referenceNumber: String = "",
    val receiptUri: String = "",
    val receiptMimeType: String = "",
    val taxAmount: Double = 0.0,
    val recurringRuleId: Long? = null,
    val recurringPeriodKey: String? = null,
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
    val frequency: String = "MONTHLY", // DAILY, WEEKLY, MONTHLY, YEARLY, CUSTOM_DAYS
    val customIntervalDays: Int = 30,
    val nextDueDateMillis: Long,
    val endDateMillis: Long? = null,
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

// ==================== UDHAR KHATA / FRIENDS ENTITIES ====================

@Entity(tableName = "udhar_contacts")
data class UdharContactEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val phoneNumber: String = "",
    val notes: String = "",
    val photoUri: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "udhar_transactions")
data class UdharTransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val contactId: Long,
    val type: String, // LENT, BORROWED, PAYMENT_RECEIVED, PAYMENT_GIVEN
    val amount: Double,
    val dateMillis: Long = System.currentTimeMillis(),
    val notes: String = "",
    val paymentMethod: String = "CASH",
    val createdAt: Long = System.currentTimeMillis()
)

// ==================== GROUP EXPENSE MANAGEMENT ENTITIES ====================

@Entity(tableName = "expense_groups")
data class ExpenseGroupEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val iconName: String = "Groups",
    val description: String = "",
    val photoUri: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "group_members")
data class GroupMemberEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val groupId: Long,
    val contactId: Long? = null,
    val name: String,
    val phoneNumber: String = "",
    val isCurrentUser: Boolean = false
)

@Entity(tableName = "group_expenses")
data class GroupExpenseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val groupId: Long,
    val title: String,
    val amount: Double,
    val paidByMemberId: Long,
    val categoryName: String = "General",
    val dateMillis: Long = System.currentTimeMillis(),
    val splitMethod: String = "EQUAL", // EQUAL, CUSTOM, PERCENTAGE
    val receiptUri: String = "",
    val notes: String = "",
    val isSettlement: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "group_expense_splits")
data class GroupExpenseSplitEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val expenseId: Long,
    val memberId: Long,
    val shareAmount: Double,
    val percentage: Double = 0.0
)
