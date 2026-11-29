package com.example.data.repository

import androidx.room.withTransaction
import com.example.data.local.AccountEntity
import com.example.data.local.BudgetEntity
import com.example.data.local.CategoryEntity
import com.example.data.local.RecurringRuleEntity
import com.example.data.local.RupeeFlowDatabase
import com.example.data.local.SavingsGoalEntity
import com.example.data.local.TransactionEntity
import com.example.data.model.CurrencyOption
import com.example.data.model.DateFormatOption
import com.example.data.model.FinancialYearStart
import com.example.data.model.RecurrenceFrequency
import com.example.data.model.TransactionType
import com.example.data.preferences.SettingsDataStore
import com.example.data.preferences.UserSettings
import com.example.util.DateUtils
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar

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
        if (tx.type == TransactionType.TRANSFER.name) {
            require(tx.toAccountId != null && tx.toAccountId != tx.accountId) {
                "Transfer requires two distinct accounts."
            }
        }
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

    /**
     * Generates due recurring transactions up to [nowMillis] without ever duplicating a period.
     * Returns count of newly generated transactions.
     */
    suspend fun processDueRecurringRules(nowMillis: Long = System.currentTimeMillis()): Int {
        var generatedCount = 0
        val endOfToday = DateUtils.endOfDay(nowMillis)
        db.withTransaction {
            val rules = db.recurringRuleDao().getAll().filter { it.isActive }
            for (rule in rules) {
                var due = rule.nextDueDateMillis
                var updatedLastGen = rule.lastGeneratedDateMillis
                var safetyGuard = 0
                while (due <= endOfToday && safetyGuard < 36) {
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
                    safetyGuard++
                }
                if (due != rule.nextDueDateMillis || updatedLastGen != rule.lastGeneratedDateMillis) {
                    db.recurringRuleDao().update(
                        rule.copy(
                            nextDueDateMillis = due,
                            lastGeneratedDateMillis = updatedLastGen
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
            db.recurringRuleDao().update(
                rule.copy(
                    nextDueDateMillis = nextDue,
                    lastGeneratedDateMillis = due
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
            RecurrenceFrequency.QUARTERLY -> cal.add(Calendar.MONTH, 3)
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

    // --- Settings ---
    suspend fun updateProfile(name: String, email: String, appTitle: String) =
        settingsDataStore.updateProfile(name, email, appTitle)

    suspend fun updateCurrency(currency: CurrencyOption) = settingsDataStore.updateCurrency(currency)
    suspend fun updateDateFormat(format: DateFormatOption) = settingsDataStore.updateDateFormat(format)
    suspend fun updateFinancialYear(fy: FinancialYearStart) = settingsDataStore.updateFinancialYear(fy)
    suspend fun setDarkTheme(dark: Boolean) = settingsDataStore.setDarkTheme(dark)
    suspend fun setDailyCapOverride(cap: Double) = settingsDataStore.setDailyCapOverride(cap)

    // --- Full JSON Backup & Restore ---
    suspend fun exportFullBackupJson(): String {
        val accounts = db.accountDao().getAll()
        val categories = db.categoryDao().getAll()
        val transactions = db.transactionDao().getAll()
        val budgets = db.budgetDao().getAll()
        val recurring = db.recurringRuleDao().getAll()
        val goals = db.savingsGoalDao().getAll()
        val settings = settingsDataStore.settingsFlow.first()

        val root = JSONObject().apply {
            put("app", "Hisab Khata-AI")
            put("developer", "Hamiflab")
            put("schemaVersion", 1)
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

        db.withTransaction {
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

        transactions.size
    }

    suspend fun resetAllData() {
        db.withTransaction {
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
