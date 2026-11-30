package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface AccountDao {
    @Query("SELECT * FROM accounts ORDER BY createdAt ASC")
    fun observeAll(): Flow<List<AccountEntity>>

    @Query("SELECT * FROM accounts ORDER BY createdAt ASC")
    suspend fun getAll(): List<AccountEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(account: AccountEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(accounts: List<AccountEntity>)

    @Update
    suspend fun update(account: AccountEntity)

    @Query("DELETE FROM accounts WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM accounts")
    suspend fun deleteAll()
}

@Dao
interface CategoryDao {
    @Query("SELECT * FROM categories ORDER BY type ASC, isDefault DESC, name ASC")
    fun observeAll(): Flow<List<CategoryEntity>>

    @Query("SELECT * FROM categories ORDER BY type ASC, isDefault DESC, name ASC")
    suspend fun getAll(): List<CategoryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(category: CategoryEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(categories: List<CategoryEntity>)

    @Update
    suspend fun update(category: CategoryEntity)

    @Query("DELETE FROM categories WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM categories")
    suspend fun deleteAll()
}

@Dao
interface TransactionDao {
    @Query("SELECT * FROM transactions ORDER BY dateMillis DESC, id DESC")
    fun observeAll(): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions ORDER BY dateMillis DESC, id DESC")
    suspend fun getAll(): List<TransactionEntity>

    @Query("SELECT * FROM transactions WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): TransactionEntity?

    @Query("SELECT COUNT(*) FROM transactions WHERE recurringRuleId = :ruleId AND recurringPeriodKey = :periodKey")
    suspend fun countByRecurringKey(ruleId: Long, periodKey: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(transaction: TransactionEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(transactions: List<TransactionEntity>)

    @Update
    suspend fun update(transaction: TransactionEntity)

    @Query("DELETE FROM transactions WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM transactions WHERE accountId = :accountId OR toAccountId = :accountId")
    suspend fun deleteByAccountId(accountId: Long)

    @Query("DELETE FROM transactions")
    suspend fun deleteAll()
}

@Dao
interface BudgetDao {
    @Query("SELECT * FROM budgets ORDER BY CASE WHEN categoryId IS NULL THEN 0 ELSE 1 END, createdAt ASC")
    fun observeAll(): Flow<List<BudgetEntity>>

    @Query("SELECT * FROM budgets ORDER BY createdAt ASC")
    suspend fun getAll(): List<BudgetEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(budget: BudgetEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(budgets: List<BudgetEntity>)

    @Update
    suspend fun update(budget: BudgetEntity)

    @Query("DELETE FROM budgets WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM budgets")
    suspend fun deleteAll()
}

@Dao
interface RecurringRuleDao {
    @Query("SELECT * FROM recurring_rules ORDER BY isActive DESC, nextDueDateMillis ASC")
    fun observeAll(): Flow<List<RecurringRuleEntity>>

    @Query("SELECT * FROM recurring_rules ORDER BY nextDueDateMillis ASC")
    suspend fun getAll(): List<RecurringRuleEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(rule: RecurringRuleEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(rules: List<RecurringRuleEntity>)

    @Update
    suspend fun update(rule: RecurringRuleEntity)

    @Query("DELETE FROM recurring_rules WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM recurring_rules")
    suspend fun deleteAll()
}

@Dao
interface SavingsGoalDao {
    @Query("SELECT * FROM savings_goals ORDER BY isCompleted ASC, targetDateMillis ASC")
    fun observeAll(): Flow<List<SavingsGoalEntity>>

    @Query("SELECT * FROM savings_goals ORDER BY targetDateMillis ASC")
    suspend fun getAll(): List<SavingsGoalEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(goal: SavingsGoalEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(goals: List<SavingsGoalEntity>)

    @Update
    suspend fun update(goal: SavingsGoalEntity)

    @Query("DELETE FROM savings_goals WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM savings_goals")
    suspend fun deleteAll()
}

@Dao
interface UdharContactDao {
    @Query("SELECT * FROM udhar_contacts ORDER BY name COLLATE NOCASE ASC")
    fun observeAll(): Flow<List<UdharContactEntity>>

    @Query("SELECT * FROM udhar_contacts ORDER BY name COLLATE NOCASE ASC")
    suspend fun getAll(): List<UdharContactEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(contact: UdharContactEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(contacts: List<UdharContactEntity>)

    @Update
    suspend fun update(contact: UdharContactEntity)

    @Query("DELETE FROM udhar_contacts WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM udhar_contacts")
    suspend fun deleteAll()
}

@Dao
interface UdharTransactionDao {
    @Query("SELECT * FROM udhar_transactions ORDER BY dateMillis DESC, id DESC")
    fun observeAll(): Flow<List<UdharTransactionEntity>>

    @Query("SELECT * FROM udhar_transactions ORDER BY dateMillis DESC, id DESC")
    suspend fun getAll(): List<UdharTransactionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(tx: UdharTransactionEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(txs: List<UdharTransactionEntity>)

    @Update
    suspend fun update(tx: UdharTransactionEntity)

    @Query("DELETE FROM udhar_transactions WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM udhar_transactions WHERE contactId = :contactId")
    suspend fun deleteByContactId(contactId: Long)

    @Query("DELETE FROM udhar_transactions")
    suspend fun deleteAll()
}

@Dao
interface ExpenseGroupDao {
    @Query("SELECT * FROM expense_groups ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<ExpenseGroupEntity>>

    @Query("SELECT * FROM expense_groups ORDER BY createdAt DESC")
    suspend fun getAll(): List<ExpenseGroupEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(group: ExpenseGroupEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(groups: List<ExpenseGroupEntity>)

    @Update
    suspend fun update(group: ExpenseGroupEntity)

    @Query("DELETE FROM expense_groups WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM expense_groups")
    suspend fun deleteAll()
}

@Dao
interface GroupMemberDao {
    @Query("SELECT * FROM group_members ORDER BY isCurrentUser DESC, name COLLATE NOCASE ASC")
    fun observeAll(): Flow<List<GroupMemberEntity>>

    @Query("SELECT * FROM group_members ORDER BY id ASC")
    suspend fun getAll(): List<GroupMemberEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(member: GroupMemberEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(members: List<GroupMemberEntity>)

    @Update
    suspend fun update(member: GroupMemberEntity)

    @Query("DELETE FROM group_members WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM group_members WHERE groupId = :groupId")
    suspend fun deleteByGroupId(groupId: Long)

    @Query("DELETE FROM group_members")
    suspend fun deleteAll()
}

@Dao
interface GroupExpenseDao {
    @Query("SELECT * FROM group_expenses ORDER BY dateMillis DESC, id DESC")
    fun observeAll(): Flow<List<GroupExpenseEntity>>

    @Query("SELECT * FROM group_expenses ORDER BY dateMillis DESC, id DESC")
    suspend fun getAll(): List<GroupExpenseEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(expense: GroupExpenseEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(expenses: List<GroupExpenseEntity>)

    @Update
    suspend fun update(expense: GroupExpenseEntity)

    @Query("DELETE FROM group_expenses WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM group_expenses WHERE groupId = :groupId")
    suspend fun deleteByGroupId(groupId: Long)

    @Query("DELETE FROM group_expenses")
    suspend fun deleteAll()
}

@Dao
interface GroupExpenseSplitDao {
    @Query("SELECT * FROM group_expense_splits ORDER BY id ASC")
    fun observeAll(): Flow<List<GroupExpenseSplitEntity>>

    @Query("SELECT * FROM group_expense_splits ORDER BY id ASC")
    suspend fun getAll(): List<GroupExpenseSplitEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(splits: List<GroupExpenseSplitEntity>)

    @Query("DELETE FROM group_expense_splits WHERE expenseId = :expenseId")
    suspend fun deleteByExpenseId(expenseId: Long)

    @Query("DELETE FROM group_expense_splits WHERE expenseId IN (SELECT id FROM group_expenses WHERE groupId = :groupId)")
    suspend fun deleteByGroupId(groupId: Long)

    @Query("DELETE FROM group_expense_splits")
    suspend fun deleteAll()
}
