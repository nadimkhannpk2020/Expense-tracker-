package com.example.data.repository

import androidx.room.withTransaction
import com.example.data.local.AccountEntity
import com.example.data.local.BudgetEntity
import com.example.data.local.CategoryEntity
import com.example.data.local.ExpenseGroupEntity
import com.example.data.local.GroupExpenseEntity
import com.example.data.local.GroupExpenseSplitEntity
import com.example.data.local.GroupMemberEntity
import com.example.data.local.RecurringRuleEntity
import com.example.data.local.RupeeFlowDatabase
import com.example.data.local.SavingsGoalEntity
import com.example.data.local.TransactionEntity
import com.example.data.local.UdharContactEntity
import com.example.data.local.UdharTransactionEntity
import com.example.data.model.CurrencyOption
import com.example.data.model.DateFormatOption
import com.example.data.model.FinancialYearStart
import com.example.data.model.RecurrenceFrequency
import com.example.data.model.TransactionType
import com.example.data.model.UdharTransactionType
import com.example.data.preferences.SettingsDataStore
import com.example.data.preferences.UserSettings
import com.example.util.DateUtils
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar
import kotlin.math.abs

class FinanceRepository(
    private val db: RupeeFlowDatabase,
    private val settingsDataStore: SettingsDataStore
) {
    val accountsFlow: Flow<List<AccountEntity>> = db.accountDao().observeAll()
    val categoriesFlow: Flow<List<CategoryEntity>> = db.categoryDao().observeAll()
    val transactionsFlow: Flow<List<TransactionEntity>> = db.transactionDao().observeAll()
    val budgetsFlow: Flow<List<BudgetEntity>> = db.budgetDao().observeAll()
    val recurringRulesFlow: Flow<List<RecurringRuleEntity>> = db.recurringRuleDao().observeAll()
    val savingsGoalsFlow: Flow<List<SavingsGoalEntity>> = db.savingsGoalDao().observeAll()
    val udharContactsFlow: Flow<List<UdharContactEntity>> = db.udharContactDao().observeAll()
    val udharTransactionsFlow: Flow<List<UdharTransactionEntity>> = db.udharTransactionDao().observeAll()
    val expenseGroupsFlow: Flow<List<ExpenseGroupEntity>> = db.expenseGroupDao().observeAll()
    val groupMembersFlow: Flow<List<GroupMemberEntity>> = db.groupMemberDao().observeAll()
    val groupExpensesFlow: Flow<List<GroupExpenseEntity>> = db.groupExpenseDao().observeAll()
    val groupExpenseSplitsFlow: Flow<List<GroupExpenseSplitEntity>> = db.groupExpenseSplitDao().observeAll()
    val settingsFlow: Flow<UserSettings> = settingsDataStore.settingsFlow

    suspend fun ensureDefaultsSeeded() {
        db.withTransaction {
            if (db.categoryDao().getAll().isEmpty()) {
                db.categoryDao().insertAll(RupeeFlowDatabase.defaultCategories())
            }
            if (db.accountDao().getAll().isEmpty()) {
                db.accountDao().insertAll(RupeeFlowDatabase.defaultAccounts())
            }
        }
    }

    // --- Transactions ---
    suspend fun saveTransaction(tx: TransactionEntity): Long {
        require(tx.amount > 0.0) { "Transaction amount must be greater than zero." }
        return if (tx.id == 0L) {
            db.transactionDao().insert(tx)
        } else {
            db.transactionDao().update(tx)
            tx.id
        }
    }

    suspend fun duplicateTransaction(tx: TransactionEntity): Long {
        val copy = tx.copy(
            id = 0L,
            dateMillis = System.currentTimeMillis(),
            recurringRuleId = null,
            recurringPeriodKey = null,
            createdAt = System.currentTimeMillis()
        )
        return db.transactionDao().insert(copy)
    }

    suspend fun deleteTransaction(id: Long) = db.transactionDao().deleteById(id)

    // --- Accounts ---
    suspend fun saveAccount(account: AccountEntity): Long {
        require(account.name.isNotBlank()) { "Account name cannot be blank." }
        return if (account.id == 0L) {
            db.accountDao().insert(account)
        } else {
            db.accountDao().update(account)
            account.id
        }
    }

    suspend fun deleteAccount(id: Long, deleteAssociatedTransactions: Boolean = true) {
        db.withTransaction {
            if (deleteAssociatedTransactions) {
                db.transactionDao().deleteByAccountId(id)
            }
            db.accountDao().deleteById(id)
        }
    }

    // --- Categories ---
    suspend fun saveCategory(category: CategoryEntity): Long {
        require(category.name.isNotBlank()) { "Category name cannot be blank." }
        return if (category.id == 0L) {
            db.categoryDao().insert(category)
        } else {
            db.categoryDao().update(category)
            category.id
        }
    }

    suspend fun deleteCategory(id: Long) = db.categoryDao().deleteById(id)

    // --- Budgets ---
    suspend fun saveBudget(budget: BudgetEntity): Long {
        require(budget.amountLimit > 0.0) { "Budget limit must be greater than zero." }
        return if (budget.id == 0L) {
            db.budgetDao().insert(budget)
        } else {
            db.budgetDao().update(budget)
            budget.id
        }
    }

    suspend fun deleteBudget(id: Long) = db.budgetDao().deleteById(id)

    // --- Recurring Rules & Duplicate-Safe Generation ---
    suspend fun saveRecurringRule(rule: RecurringRuleEntity): Long {
        require(rule.amount > 0.0) { "Recurring amount must be greater than zero." }
        require(rule.title.isNotBlank()) { "Recurring title cannot be blank." }
        return if (rule.id == 0L) {
            db.recurringRuleDao().insert(rule)
        } else {
            db.recurringRuleDao().update(rule)
            rule.id
        }
    }

    suspend fun deleteRecurringRule(id: Long) = db.recurringRuleDao().deleteById(id)

    suspend fun processDueRecurringRules(nowMillis: Long = System.currentTimeMillis()): Int {
        var generatedCount = 0
        val endOfToday = DateUtils.endOfDay(nowMillis)
        db.withTransaction {
            val rules = db.recurringRuleDao().getAll().filter { it.isActive }
            for (rule in rules) {
                var due = rule.nextDueDateMillis
                var updatedLastGen = rule.lastGeneratedDateMillis
                var active = rule.isActive
                val ruleEnd = rule.endDateMillis?.let { DateUtils.endOfDay(it) }
                var safetyGuard = 0
                while (due <= endOfToday && safetyGuard < 36) {
                    if (ruleEnd != null && due > ruleEnd) {
                        active = false
                        break
                    }
                    val periodKey = "rule_${rule.id}_${DateUtils.formatDayKey(due)}"
                    val existing = db.transactionDao().countByRecurringKey(rule.id, periodKey)
                    if (existing == 0) {
                        db.transactionDao().insert(
                            TransactionEntity(
                                title = rule.title,
                                amount = rule.amount,
                                type = rule.type,
                                dateMillis = due,
                                categoryId = rule.categoryId,
                                subcategory = rule.subcategory,
                                accountId = rule.accountId,
                                paymentMethod = rule.paymentMethod,
                                notes = if (rule.notes.isBlank()) "Auto-generated recurring entry" else rule.notes,
                                recurringRuleId = rule.id,
                                recurringPeriodKey = periodKey
                            )
                        )
                        generatedCount++
                        updatedLastGen = due
                    }
                    due = advanceRecurrenceDate(due, rule.frequency, rule.customIntervalDays)
                    if (ruleEnd != null && due > ruleEnd) {
                        active = false
                    }
                    safetyGuard++
                }
                if (due != rule.nextDueDateMillis || updatedLastGen != rule.lastGeneratedDateMillis || active != rule.isActive) {
                    db.recurringRuleDao().update(
                        rule.copy(
                            nextDueDateMillis = due,
                            lastGeneratedDateMillis = updatedLastGen,
                            isActive = active
                        )
                    )
                }
            }
        }
        return generatedCount
    }

    suspend fun executeSingleRecurringRuleNow(rule: RecurringRuleEntity): Boolean {
        var created = false
        db.withTransaction {
            val due = rule.nextDueDateMillis
            val periodKey = "rule_${rule.id}_${DateUtils.formatDayKey(due)}"
            if (db.transactionDao().countByRecurringKey(rule.id, periodKey) == 0) {
                db.transactionDao().insert(
                    TransactionEntity(
                        title = rule.title,
                        amount = rule.amount,
                        type = rule.type,
                        dateMillis = due,
                        categoryId = rule.categoryId,
                        subcategory = rule.subcategory,
                        accountId = rule.accountId,
                        paymentMethod = rule.paymentMethod,
                        notes = rule.notes.ifBlank { "Recurring entry" },
                        recurringRuleId = rule.id,
                        recurringPeriodKey = periodKey
                    )
                )
                created = true
            }
            val nextDue = advanceRecurrenceDate(due, rule.frequency, rule.customIntervalDays)
            val ruleEnd = rule.endDateMillis?.let { DateUtils.endOfDay(it) }
            val stillActive = rule.isActive && (ruleEnd == null || nextDue <= ruleEnd)
            db.recurringRuleDao().update(
                rule.copy(
                    nextDueDateMillis = nextDue,
                    lastGeneratedDateMillis = due,
                    isActive = stillActive
                )
            )
        }
        return created
    }

    fun advanceRecurrenceDate(currentMillis: Long, frequency: String, customDays: Int): Long {
        val cal = Calendar.getInstance().apply { timeInMillis = currentMillis }
        when (RecurrenceFrequency.entries.firstOrNull { it.name == frequency } ?: RecurrenceFrequency.MONTHLY) {
            RecurrenceFrequency.DAILY -> cal.add(Calendar.DAY_OF_YEAR, 1)
            RecurrenceFrequency.WEEKLY -> cal.add(Calendar.WEEK_OF_YEAR, 1)
            RecurrenceFrequency.MONTHLY -> cal.add(Calendar.MONTH, 1)
            RecurrenceFrequency.YEARLY -> cal.add(Calendar.YEAR, 1)
            RecurrenceFrequency.CUSTOM_DAYS -> cal.add(Calendar.DAY_OF_YEAR, customDays.coerceAtLeast(1))
        }
        return cal.timeInMillis
    }

    // --- Savings Goals ---
    suspend fun saveSavingsGoal(goal: SavingsGoalEntity): Long {
        require(goal.targetAmount > 0.0) { "Goal target amount must be greater than zero." }
        val normalized = goal.copy(
            currentAmount = goal.currentAmount.coerceAtLeast(0.0),
            isCompleted = goal.currentAmount >= goal.targetAmount
        )
        return if (normalized.id == 0L) {
            db.savingsGoalDao().insert(normalized)
        } else {
            db.savingsGoalDao().update(normalized)
            normalized.id
        }
    }

    suspend fun contributeToGoal(goal: SavingsGoalEntity, deltaAmount: Double) {
        val updatedAmount = (goal.currentAmount + deltaAmount).coerceAtLeast(0.0)
        db.savingsGoalDao().update(
            goal.copy(
                currentAmount = updatedAmount,
                isCompleted = updatedAmount >= goal.targetAmount
            )
        )
    }

    suspend fun deleteSavingsGoal(id: Long) = db.savingsGoalDao().deleteById(id)

    // ==================== UDHAR KHATA / FRIENDS ====================

    suspend fun saveUdharContact(contact: UdharContactEntity): Long {
        require(contact.name.isNotBlank()) { "Contact name cannot be blank." }
        return if (contact.id == 0L) {
            db.udharContactDao().insert(contact)
        } else {
            db.udharContactDao().update(contact)
            contact.id
        }
    }

    suspend fun deleteUdharContact(contactId: Long) {
        db.withTransaction {
            db.udharTransactionDao().deleteByContactId(contactId)
            db.udharContactDao().deleteById(contactId)
        }
    }

    suspend fun saveUdharTransaction(tx: UdharTransactionEntity): Long {
        require(tx.amount > 0.0) { "Amount must be greater than zero." }
        require(tx.contactId > 0L) { "Please select a person." }
        return if (tx.id == 0L) {
            db.udharTransactionDao().insert(tx)
        } else {
            db.udharTransactionDao().update(tx)
            tx.id
        }
    }

    suspend fun deleteUdharTransaction(txId: Long) = db.udharTransactionDao().deleteById(txId)

    suspend fun settleUdharContactBalance(contactId: Long, currentNetBalance: Double) {
        if (abs(currentNetBalance) <= 0.005) return
        val settlementType = if (currentNetBalance > 0) {
            UdharTransactionType.PAYMENT_RECEIVED.name
        } else {
            UdharTransactionType.PAYMENT_GIVEN.name
        }
        db.udharTransactionDao().insert(
            UdharTransactionEntity(
                contactId = contactId,
                type = settlementType,
                amount = abs(currentNetBalance),
                dateMillis = System.currentTimeMillis(),
                notes = "Full balance settled",
                paymentMethod = "CASH"
            )
        )
    }

    // ==================== GROUP EXPENSE MANAGEMENT ====================

    suspend fun saveGroupWithMembers(
        group: ExpenseGroupEntity,
        members: List<GroupMemberEntity>
    ): Long {
        require(group.name.isNotBlank()) { "Group name cannot be blank." }
        return db.withTransaction {
            val groupId = if (group.id == 0L) {
                db.expenseGroupDao().insert(group)
            } else {
                db.expenseGroupDao().update(group)
                group.id
            }
            if (group.id == 0L) {
                val normalized = members.ifEmpty {
                    listOf(GroupMemberEntity(groupId = groupId, name = "You", isCurrentUser = true))
                }.map { it.copy(id = 0L, groupId = groupId) }
                db.groupMemberDao().insertAll(normalized)
            } else if (members.isNotEmpty()) {
                val existing = db.groupMemberDao().getAll().filter { it.groupId == groupId }
                val existingNames = existing.map { it.name.lowercase() }.toSet()
                val toAdd = members.filter { it.id == 0L && it.name.lowercase() !in existingNames }
                    .map { it.copy(groupId = groupId) }
                if (toAdd.isNotEmpty()) {
                    db.groupMemberDao().insertAll(toAdd)
                }
            }
            groupId
        }
    }

    suspend fun addGroupMember(member: GroupMemberEntity): Long {
        require(member.name.isNotBlank()) { "Member name cannot be blank." }
        return db.groupMemberDao().insert(member)
    }

    suspend fun deleteGroupMember(memberId: Long) = db.groupMemberDao().deleteById(memberId)

    suspend fun deleteGroup(groupId: Long) {
        db.withTransaction {
            db.groupExpenseSplitDao().deleteByGroupId(groupId)
            db.groupExpenseDao().deleteByGroupId(groupId)
            db.groupMemberDao().deleteByGroupId(groupId)
            db.expenseGroupDao().deleteById(groupId)
        }
    }

    suspend fun saveGroupExpenseWithSplits(
        expense: GroupExpenseEntity,
        splits: List<GroupExpenseSplitEntity>
    ): Long {
        require(expense.amount > 0.0) { "Expense amount must be greater than zero." }
        require(splits.isNotEmpty()) { "Select at least one member to split with." }
        return db.withTransaction {
            val expenseId = if (expense.id == 0L) {
                db.groupExpenseDao().insert(expense)
            } else {
                db.groupExpenseDao().update(expense)
                db.groupExpenseSplitDao().deleteByExpenseId(expense.id)
                expense.id
            }
            db.groupExpenseSplitDao().insertAll(
                splits.map { it.copy(id = 0L, expenseId = expenseId) }
            )
            expenseId
        }
    }

    suspend fun deleteGroupExpense(expenseId: Long) {
        db.withTransaction {
            db.groupExpenseSplitDao().deleteByExpenseId(expenseId)
            db.groupExpenseDao().deleteById(expenseId)
        }
    }

    // --- Settings ---
    suspend fun updateProfile(name: String, email: String, appTitle: String) =
        settingsDataStore.updateProfile(name, email, appTitle)

    suspend fun updateCurrency(currency: CurrencyOption) = settingsDataStore.updateCurrency(currency)
    suspend fun updateDateFormat(format: DateFormatOption) = settingsDataStore.updateDateFormat(format)
    suspend fun updateFinancialYear(fy: FinancialYearStart) = settingsDataStore.updateFinancialYear(fy)
    suspend fun setDarkTheme(dark: Boolean) = settingsDataStore.setDarkTheme(dark)
    suspend fun setDailyCapOverride(cap: Double) = settingsDataStore.setDailyCapOverride(cap)

    // --- Full JSON Backup & Restore (Schema v2: Includes Udhar & Groups) ---
    suspend fun exportFullBackupJson(): String {
        val accounts = db.accountDao().getAll()
        val categories = db.categoryDao().getAll()
        val transactions = db.transactionDao().getAll()
        val budgets = db.budgetDao().getAll()
        val recurring = db.recurringRuleDao().getAll()
        val goals = db.savingsGoalDao().getAll()
        val udharContacts = db.udharContactDao().getAll()
        val udharTxs = db.udharTransactionDao().getAll()
        val groups = db.expenseGroupDao().getAll()
        val groupMembers = db.groupMemberDao().getAll()
        val groupExpenses = db.groupExpenseDao().getAll()
        val groupSplits = db.groupExpenseSplitDao().getAll()
        val settings = settingsDataStore.settingsFlow.first()

        val root = JSONObject().apply {
            put("app", "Hisab Khata-AI")
            put("developer", "Hamiflab")
            put("schemaVersion", 2)
            put("exportedAt", System.currentTimeMillis())

            put("settings", JSONObject().apply {
                put("userName", settings.userName)
                put("userEmail", settings.userEmail)
                put("appTitle", settings.appTitle)
                put("currency", settings.currency.code)
                put("dateFormat", settings.dateFormat.pattern)
                put("financialYearStart", settings.financialYearStart.name)
                put("darkTheme", settings.darkTheme)
                put("smartDailyCapOverride", settings.smartDailyCapOverride)
            })

            put("accounts", JSONArray().apply {
                accounts.forEach { a ->
                    put(JSONObject().apply {
                        put("id", a.id)
                        put("name", a.name)
                        put("type", a.type)
                        put("openingBalance", a.openingBalance)
                        put("colorHex", a.colorHex)
                        put("iconName", a.iconName)
                        put("note", a.note)
                        put("createdAt", a.createdAt)
                    })
                }
            })

            put("categories", JSONArray().apply {
                categories.forEach { c ->
                    put(JSONObject().apply {
                        put("id", c.id)
                        put("name", c.name)
                        put("type", c.type)
                        put("subcategoriesCsv", c.subcategoriesCsv)
                        put("iconName", c.iconName)
                        put("colorHex", c.colorHex)
                        put("isDefault", c.isDefault)
                    })
                }
            })

            put("transactions", JSONArray().apply {
                transactions.forEach { t ->
                    put(JSONObject().apply {
                        put("id", t.id)
                        put("title", t.title)
                        put("amount", t.amount)
                        put("type", t.type)
                        put("dateMillis", t.dateMillis)
                        if (t.categoryId != null) put("categoryId", t.categoryId)
                        put("subcategory", t.subcategory)
                        put("accountId", t.accountId)
                        if (t.toAccountId != null) put("toAccountId", t.toAccountId)
                        put("paymentMethod", t.paymentMethod)
                        put("source", t.source)
                        put("notes", t.notes)
                        put("tags", t.tags)
                        put("referenceNumber", t.referenceNumber)
                        put("receiptUri", t.receiptUri)
                        put("receiptMimeType", t.receiptMimeType)
                        put("taxAmount", t.taxAmount)
                        if (t.recurringRuleId != null) put("recurringRuleId", t.recurringRuleId)
                        if (t.recurringPeriodKey != null) put("recurringPeriodKey", t.recurringPeriodKey)
                        put("createdAt", t.createdAt)
                    })
                }
            })

            put("budgets", JSONArray().apply {
                budgets.forEach { b ->
                    put(JSONObject().apply {
                        put("id", b.id)
                        put("name", b.name)
                        if (b.categoryId != null) put("categoryId", b.categoryId)
                        put("amountLimit", b.amountLimit)
                        put("periodType", b.periodType)
                        if (b.customStartMillis != null) put("customStartMillis", b.customStartMillis)
                        if (b.customEndMillis != null) put("customEndMillis", b.customEndMillis)
                        put("createdAt", b.createdAt)
                    })
                }
            })

            put("recurringRules", JSONArray().apply {
                recurring.forEach { r ->
                    put(JSONObject().apply {
                        put("id", r.id)
                        put("title", r.title)
                        put("amount", r.amount)
                        put("type", r.type)
                        if (r.categoryId != null) put("categoryId", r.categoryId)
                        put("subcategory", r.subcategory)
                        put("accountId", r.accountId)
                        put("paymentMethod", r.paymentMethod)
                        put("frequency", r.frequency)
                        put("customIntervalDays", r.customIntervalDays)
                        put("nextDueDateMillis", r.nextDueDateMillis)
                        if (r.endDateMillis != null) put("endDateMillis", r.endDateMillis)
                        if (r.lastGeneratedDateMillis != null) put("lastGeneratedDateMillis", r.lastGeneratedDateMillis)
                        put("notes", r.notes)
                        put("isActive", r.isActive)
                        put("createdAt", r.createdAt)
                    })
                }
            })

            put("savingsGoals", JSONArray().apply {
                goals.forEach { g ->
                    put(JSONObject().apply {
                        put("id", g.id)
                        put("name", g.name)
                        put("targetAmount", g.targetAmount)
                        put("currentAmount", g.currentAmount)
                        put("targetDateMillis", g.targetDateMillis)
                        put("iconName", g.iconName)
                        put("colorHex", g.colorHex)
                        put("notes", g.notes)
                        put("isCompleted", g.isCompleted)
                        put("createdAt", g.createdAt)
                    })
                }
            })

            put("udharContacts", JSONArray().apply {
                udharContacts.forEach { c ->
                    put(JSONObject().apply {
                        put("id", c.id)
                        put("name", c.name)
                        put("phoneNumber", c.phoneNumber)
                        put("notes", c.notes)
                        put("photoUri", c.photoUri)
                        put("createdAt", c.createdAt)
                    })
                }
            })

            put("udharTransactions", JSONArray().apply {
                udharTxs.forEach { t ->
                    put(JSONObject().apply {
                        put("id", t.id)
                        put("contactId", t.contactId)
                        put("type", t.type)
                        put("amount", t.amount)
                        put("dateMillis", t.dateMillis)
                        put("notes", t.notes)
                        put("paymentMethod", t.paymentMethod)
                        put("createdAt", t.createdAt)
                    })
                }
            })

            put("expenseGroups", JSONArray().apply {
                groups.forEach { g ->
                    put(JSONObject().apply {
                        put("id", g.id)
                        put("name", g.name)
                        put("iconName", g.iconName)
                        put("description", g.description)
                        put("photoUri", g.photoUri)
                        put("createdAt", g.createdAt)
                    })
                }
            })

            put("groupMembers", JSONArray().apply {
                groupMembers.forEach { m ->
                    put(JSONObject().apply {
                        put("id", m.id)
                        put("groupId", m.groupId)
                        if (m.contactId != null) put("contactId", m.contactId)
                        put("name", m.name)
                        put("phoneNumber", m.phoneNumber)
                        put("isCurrentUser", m.isCurrentUser)
                    })
                }
            })

            put("groupExpenses", JSONArray().apply {
                groupExpenses.forEach { e ->
                    put(JSONObject().apply {
                        put("id", e.id)
                        put("groupId", e.groupId)
                        put("title", e.title)
                        put("amount", e.amount)
                        put("paidByMemberId", e.paidByMemberId)
                        put("categoryName", e.categoryName)
                        put("dateMillis", e.dateMillis)
                        put("splitMethod", e.splitMethod)
                        put("receiptUri", e.receiptUri)
                        put("notes", e.notes)
                        put("isSettlement", e.isSettlement)
                        put("createdAt", e.createdAt)
                    })
                }
            })

            put("groupExpenseSplits", JSONArray().apply {
                groupSplits.forEach { s ->
                    put(JSONObject().apply {
                        put("id", s.id)
                        put("expenseId", s.expenseId)
                        put("memberId", s.memberId)
                        put("shareAmount", s.shareAmount)
                        put("percentage", s.percentage)
                    })
                }
            })
        }
        return root.toString(2)
    }

    suspend fun restoreFromBackupJson(jsonString: String): Result<Int> = runCatching {
        val root = JSONObject(jsonString)
        val appTag = root.optString("app")
        require(appTag == "Hisab Khata-AI" || appTag == "RupeeFlow" || root.has("transactions")) {
            "Invalid Hisab Khata-AI backup file format."
        }

        val accounts = mutableListOf<AccountEntity>()
        root.optJSONArray("accounts")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                accounts += AccountEntity(
                    id = o.getLong("id"),
                    name = o.getString("name"),
                    type = o.optString("type", "CASH"),
                    openingBalance = o.optDouble("openingBalance", 0.0),
                    colorHex = o.optLong("colorHex", 0xFF006B3E),
                    iconName = o.optString("iconName", "AccountBalanceWallet"),
                    note = o.optString("note", ""),
                    createdAt = o.optLong("createdAt", System.currentTimeMillis())
                )
            }
        }

        val categories = mutableListOf<CategoryEntity>()
        root.optJSONArray("categories")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                categories += CategoryEntity(
                    id = o.getLong("id"),
                    name = o.getString("name"),
                    type = o.optString("type", TransactionType.EXPENSE.name),
                    subcategoriesCsv = o.optString("subcategoriesCsv", ""),
                    iconName = o.optString("iconName", "Category"),
                    colorHex = o.optLong("colorHex", 0xFF006B3E),
                    isDefault = o.optBoolean("isDefault", false)
                )
            }
        }

        val transactions = mutableListOf<TransactionEntity>()
        root.optJSONArray("transactions")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                transactions += TransactionEntity(
                    id = o.getLong("id"),
                    title = o.getString("title"),
                    amount = o.getDouble("amount"),
                    type = o.getString("type"),
                    dateMillis = o.getLong("dateMillis"),
                    categoryId = if (o.has("categoryId") && !o.isNull("categoryId")) o.getLong("categoryId") else null,
                    subcategory = o.optString("subcategory", ""),
                    accountId = o.getLong("accountId"),
                    toAccountId = if (o.has("toAccountId") && !o.isNull("toAccountId")) o.getLong("toAccountId") else null,
                    paymentMethod = o.optString("paymentMethod", "UPI"),
                    source = o.optString("source", ""),
                    notes = o.optString("notes", ""),
                    tags = o.optString("tags", ""),
                    referenceNumber = o.optString("referenceNumber", ""),
                    receiptUri = o.optString("receiptUri", ""),
                    receiptMimeType = o.optString("receiptMimeType", ""),
                    taxAmount = o.optDouble("taxAmount", 0.0),
                    recurringRuleId = if (o.has("recurringRuleId") && !o.isNull("recurringRuleId")) o.getLong("recurringRuleId") else null,
                    recurringPeriodKey = if (o.has("recurringPeriodKey") && !o.isNull("recurringPeriodKey")) o.getString("recurringPeriodKey") else null,
                    createdAt = o.optLong("createdAt", System.currentTimeMillis())
                )
            }
        }

        val budgets = mutableListOf<BudgetEntity>()
        root.optJSONArray("budgets")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                budgets += BudgetEntity(
                    id = o.getLong("id"),
                    name = o.getString("name"),
                    categoryId = if (o.has("categoryId") && !o.isNull("categoryId")) o.getLong("categoryId") else null,
                    amountLimit = o.getDouble("amountLimit"),
                    periodType = o.optString("periodType", "MONTHLY"),
                    customStartMillis = if (o.has("customStartMillis") && !o.isNull("customStartMillis")) o.getLong("customStartMillis") else null,
                    customEndMillis = if (o.has("customEndMillis") && !o.isNull("customEndMillis")) o.getLong("customEndMillis") else null,
                    createdAt = o.optLong("createdAt", System.currentTimeMillis())
                )
            }
        }

        val recurring = mutableListOf<RecurringRuleEntity>()
        root.optJSONArray("recurringRules")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                recurring += RecurringRuleEntity(
                    id = o.getLong("id"),
                    title = o.getString("title"),
                    amount = o.getDouble("amount"),
                    type = o.getString("type"),
                    categoryId = if (o.has("categoryId") && !o.isNull("categoryId")) o.getLong("categoryId") else null,
                    subcategory = o.optString("subcategory", ""),
                    accountId = o.getLong("accountId"),
                    paymentMethod = o.optString("paymentMethod", "UPI"),
                    frequency = o.optString("frequency", "MONTHLY"),
                    customIntervalDays = o.optInt("customIntervalDays", 30),
                    nextDueDateMillis = o.getLong("nextDueDateMillis"),
                    endDateMillis = if (o.has("endDateMillis") && !o.isNull("endDateMillis")) o.getLong("endDateMillis") else null,
                    lastGeneratedDateMillis = if (o.has("lastGeneratedDateMillis") && !o.isNull("lastGeneratedDateMillis")) o.getLong("lastGeneratedDateMillis") else null,
                    notes = o.optString("notes", ""),
                    isActive = o.optBoolean("isActive", true),
                    createdAt = o.optLong("createdAt", System.currentTimeMillis())
                )
            }
        }

        val goals = mutableListOf<SavingsGoalEntity>()
        root.optJSONArray("savingsGoals")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                goals += SavingsGoalEntity(
                    id = o.getLong("id"),
                    name = o.getString("name"),
                    targetAmount = o.getDouble("targetAmount"),
                    currentAmount = o.optDouble("currentAmount", 0.0),
                    targetDateMillis = o.getLong("targetDateMillis"),
                    iconName = o.optString("iconName", "Savings"),
                    colorHex = o.optLong("colorHex", 0xFF006B3E),
                    notes = o.optString("notes", ""),
                    isCompleted = o.optBoolean("isCompleted", false),
                    createdAt = o.optLong("createdAt", System.currentTimeMillis())
                )
            }
        }

        val udharContacts = mutableListOf<UdharContactEntity>()
        root.optJSONArray("udharContacts")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                udharContacts += UdharContactEntity(
                    id = o.getLong("id"),
                    name = o.getString("name"),
                    phoneNumber = o.optString("phoneNumber", ""),
                    notes = o.optString("notes", ""),
                    photoUri = o.optString("photoUri", ""),
                    createdAt = o.optLong("createdAt", System.currentTimeMillis())
                )
            }
        }

        val udharTxs = mutableListOf<UdharTransactionEntity>()
        root.optJSONArray("udharTransactions")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                udharTxs += UdharTransactionEntity(
                    id = o.getLong("id"),
                    contactId = o.getLong("contactId"),
                    type = o.getString("type"),
                    amount = o.getDouble("amount"),
                    dateMillis = o.getLong("dateMillis"),
                    notes = o.optString("notes", ""),
                    paymentMethod = o.optString("paymentMethod", "CASH"),
                    createdAt = o.optLong("createdAt", System.currentTimeMillis())
                )
            }
        }

        val groups = mutableListOf<ExpenseGroupEntity>()
        root.optJSONArray("expenseGroups")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                groups += ExpenseGroupEntity(
                    id = o.getLong("id"),
                    name = o.getString("name"),
                    iconName = o.optString("iconName", "Groups"),
                    description = o.optString("description", ""),
                    photoUri = o.optString("photoUri", ""),
                    createdAt = o.optLong("createdAt", System.currentTimeMillis())
                )
            }
        }

        val groupMembers = mutableListOf<GroupMemberEntity>()
        root.optJSONArray("groupMembers")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                groupMembers += GroupMemberEntity(
                    id = o.getLong("id"),
                    groupId = o.getLong("groupId"),
                    contactId = if (o.has("contactId") && !o.isNull("contactId")) o.getLong("contactId") else null,
                    name = o.getString("name"),
                    phoneNumber = o.optString("phoneNumber", ""),
                    isCurrentUser = o.optBoolean("isCurrentUser", false)
                )
            }
        }

        val groupExpenses = mutableListOf<GroupExpenseEntity>()
        root.optJSONArray("groupExpenses")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                groupExpenses += GroupExpenseEntity(
                    id = o.getLong("id"),
                    groupId = o.getLong("groupId"),
                    title = o.getString("title"),
                    amount = o.getDouble("amount"),
                    paidByMemberId = o.getLong("paidByMemberId"),
                    categoryName = o.optString("categoryName", "General"),
                    dateMillis = o.getLong("dateMillis"),
                    splitMethod = o.optString("splitMethod", "EQUAL"),
                    receiptUri = o.optString("receiptUri", ""),
                    notes = o.optString("notes", ""),
                    isSettlement = o.optBoolean("isSettlement", false),
                    createdAt = o.optLong("createdAt", System.currentTimeMillis())
                )
            }
        }

        val groupSplits = mutableListOf<GroupExpenseSplitEntity>()
        root.optJSONArray("groupExpenseSplits")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                groupSplits += GroupExpenseSplitEntity(
                    id = o.getLong("id"),
                    expenseId = o.getLong("expenseId"),
                    memberId = o.getLong("memberId"),
                    shareAmount = o.getDouble("shareAmount"),
                    percentage = o.optDouble("percentage", 0.0)
                )
            }
        }

        db.withTransaction {
            db.groupExpenseSplitDao().deleteAll()
            db.groupExpenseDao().deleteAll()
            db.groupMemberDao().deleteAll()
            db.expenseGroupDao().deleteAll()
            db.udharTransactionDao().deleteAll()
            db.udharContactDao().deleteAll()
            db.transactionDao().deleteAll()
            db.budgetDao().deleteAll()
            db.recurringRuleDao().deleteAll()
            db.savingsGoalDao().deleteAll()
            db.accountDao().deleteAll()
            db.categoryDao().deleteAll()

            db.categoryDao().insertAll(categories.ifEmpty { RupeeFlowDatabase.defaultCategories() })
            db.accountDao().insertAll(accounts.ifEmpty { RupeeFlowDatabase.defaultAccounts() })
            if (transactions.isNotEmpty()) db.transactionDao().insertAll(transactions)
            if (budgets.isNotEmpty()) db.budgetDao().insertAll(budgets)
            if (recurring.isNotEmpty()) db.recurringRuleDao().insertAll(recurring)
            if (goals.isNotEmpty()) db.savingsGoalDao().insertAll(goals)
            if (udharContacts.isNotEmpty()) db.udharContactDao().insertAll(udharContacts)
            if (udharTxs.isNotEmpty()) db.udharTransactionDao().insertAll(udharTxs)
            if (groups.isNotEmpty()) db.expenseGroupDao().insertAll(groups)
            if (groupMembers.isNotEmpty()) db.groupMemberDao().insertAll(groupMembers)
            if (groupExpenses.isNotEmpty()) db.groupExpenseDao().insertAll(groupExpenses)
            if (groupSplits.isNotEmpty()) db.groupExpenseSplitDao().insertAll(groupSplits)
        }

        root.optJSONObject("settings")?.let { s ->
            settingsDataStore.applySettings(
                UserSettings(
                    userName = s.optString("userName", "Personal Profile"),
                    userEmail = s.optString("userEmail", ""),
                    appTitle = s.optString("appTitle", "Hisab Khata-AI"),
                    currency = CurrencyOption.fromCode(s.optString("currency", "INR")),
                    dateFormat = DateFormatOption.fromPattern(s.optString("dateFormat", "dd MMM yyyy")),
                    financialYearStart = FinancialYearStart.fromName(s.optString("financialYearStart", "APRIL")),
                    darkTheme = s.optBoolean("darkTheme", false),
                    smartDailyCapOverride = s.optDouble("smartDailyCapOverride", 0.0)
                )
            )
        }

        transactions.size + udharTxs.size + groupExpenses.size
    }

    suspend fun resetAllData() {
        db.withTransaction {
            db.groupExpenseSplitDao().deleteAll()
            db.groupExpenseDao().deleteAll()
            db.groupMemberDao().deleteAll()
            db.expenseGroupDao().deleteAll()
            db.udharTransactionDao().deleteAll()
            db.udharContactDao().deleteAll()
            db.transactionDao().deleteAll()
            db.budgetDao().deleteAll()
            db.recurringRuleDao().deleteAll()
            db.savingsGoalDao().deleteAll()
            db.accountDao().deleteAll()
            db.categoryDao().deleteAll()
            db.categoryDao().insertAll(RupeeFlowDatabase.defaultCategories())
            db.accountDao().insertAll(RupeeFlowDatabase.defaultAccounts())
        }
        settingsDataStore.resetSettings()
    }
}
