package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AccountEntity
import com.example.data.local.BudgetEntity
import com.example.data.local.RecurringRuleEntity
import com.example.data.local.RupeeFlowDatabase
import com.example.data.local.SavingsGoalEntity
import com.example.data.local.TransactionEntity
import com.example.data.model.AccountType
import com.example.data.model.BudgetPeriod
import com.example.data.model.CurrencyOption
import com.example.data.model.PaymentMethod
import com.example.data.model.RecurrenceFrequency
import com.example.data.model.TransactionType
import com.example.data.preferences.SettingsDataStore
import com.example.data.repository.FinanceRepository
import com.example.util.CurrencyFormatter
import com.example.util.ExportManager
import com.example.util.ReceiptOcrParser
import com.example.util.VoiceExpenseParser
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    private lateinit var context: Context
    private lateinit var db: RupeeFlowDatabase
    private lateinit var repo: FinanceRepository

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, RupeeFlowDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repo = FinanceRepository(db, SettingsDataStore(context))
    }

    @After
    fun teardown() {
        db.close()
    }

    @Test
    fun `app name matches Hisab Khata-AI`() {
        assertEquals("Hisab Khata-AI", context.getString(R.string.app_name))
    }

    @Test
    fun `indian currency formatting matches specification`() {
        assertEquals("₹1,25,000.00", CurrencyFormatter.format(125000.0, CurrencyOption.INR))
        assertEquals("₹18,450.00", CurrencyFormatter.format(18450.0, CurrencyOption.INR))
        assertEquals("₹640.00", CurrencyFormatter.format(640.0, CurrencyOption.INR))
        val (major, minor) = CurrencyFormatter.formatSplit(18450.0, CurrencyOption.INR)
        assertEquals("₹18,450", major)
        assertEquals(".00", minor)
    }

    @Test
    fun `voice and receipt parsers extract accurate details`() {
        val cats = RupeeFlowDatabase.defaultCategories().mapIndexed { idx, c -> c.copy(id = (idx + 1).toLong()) }
        val voice = VoiceExpenseParser.parse("Spent 250 rupees on lunch via UPI", cats)
        assertEquals(250.0, voice.amount, 0.01)
        assertEquals(TransactionType.EXPENSE, voice.type)
        assertEquals("Food & Dining", voice.matchedCategoryName)
        assertEquals(PaymentMethod.UPI, voice.paymentMethod)

        val sampleReceipt = """
            Nature's Basket
            TAX INVOICE
            Date: 26/11/2026
            A2 Milk (1L) 94.00
            Amul Butter 210.00
            CGST (9%): 45.00
            SGST (9%): 45.00
            Grand Total: ₹1,280.00
            Paid via Card
        """.trimIndent()
        val parsed = ReceiptOcrParser.parseRawReceiptText(sampleReceipt, cats.filter { it.type == "EXPENSE" })
        assertEquals("Nature's Basket", parsed.merchantName)
        assertEquals(1280.0, parsed.totalAmount, 0.01)
        assertEquals(90.0, parsed.taxAmount, 0.01)
        assertEquals(PaymentMethod.CARD, parsed.paymentMethod)
    }

    @Test
    fun `income expense edit delete transfer and recurring non-duplication integrity`() = runTest {
        repo.ensureDefaultsSeeded()
        val accounts = repo.accountsFlow.first()
        val bankId = accounts[0].id
        val cashId = accounts[1].id
        val categories = repo.categoriesFlow.first()
        val salaryCatId = categories.first { it.name == "Salary" }.id
        val foodCatId = categories.first { it.name == "Food & Dining" }.id

        // 1. Add Income (+50000 to Bank)
        val incomeId = repo.saveTransaction(
            TransactionEntity(
                title = "Monthly Salary",
                amount = 50000.0,
                type = TransactionType.INCOME.name,
                dateMillis = System.currentTimeMillis(),
                categoryId = salaryCatId,
                accountId = bankId,
                paymentMethod = PaymentMethod.NET_BANKING.name
            )
        )
        // 2. Add Expense (-1200 from Bank)
        val expenseId = repo.saveTransaction(
            TransactionEntity(
                title = "Dinner",
                amount = 1200.0,
                type = TransactionType.EXPENSE.name,
                dateMillis = System.currentTimeMillis(),
                categoryId = foodCatId,
                accountId = bankId,
                paymentMethod = PaymentMethod.UPI.name
            )
        )
        // 3. Account Transfer (5000 from Bank -> Cash)
        repo.saveTransaction(
            TransactionEntity(
                title = "ATM Withdrawal",
                amount = 5000.0,
                type = TransactionType.TRANSFER.name,
                dateMillis = System.currentTimeMillis(),
                accountId = bankId,
                toAccountId = cashId,
                paymentMethod = PaymentMethod.CASH.name
            )
        )

        var txs = repo.transactionsFlow.first()
        // Verify transfers are excluded from income & expense totals
        val totalIncome = txs.filter { it.type == TransactionType.INCOME.name }.sumOf { it.amount }
        val totalExpense = txs.filter { it.type == TransactionType.EXPENSE.name }.sumOf { it.amount }
        assertEquals(50000.0, totalIncome, 0.01)
        assertEquals(1200.0, totalExpense, 0.01)

        // Edit expense from 1200 -> 1500
        val existingExp = txs.first { it.id == expenseId }
        repo.saveTransaction(existingExp.copy(amount = 1500.0))
        txs = repo.transactionsFlow.first()
        assertEquals(1500.0, txs.filter { it.type == TransactionType.EXPENSE.name }.sumOf { it.amount }, 0.01)

        // Delete income and verify recalculation
        repo.deleteTransaction(incomeId)
        txs = repo.transactionsFlow.first()
        assertEquals(0.0, txs.filter { it.type == TransactionType.INCOME.name }.sumOf { it.amount }, 0.01)

        // Recurring duplicate prevention check
        val todayMillis = System.currentTimeMillis()
        repo.saveRecurringRule(
            RecurringRuleEntity(
                title = "Broadband Bill",
                amount = 999.0,
                type = TransactionType.EXPENSE.name,
                categoryId = foodCatId,
                accountId = bankId,
                frequency = RecurrenceFrequency.MONTHLY.name,
                nextDueDateMillis = todayMillis
            )
        )
        val firstRunCount = repo.processDueRecurringRules(todayMillis)
        val secondRunCount = repo.processDueRecurringRules(todayMillis)
        assertEquals(1, firstRunCount)
        assertEquals(0, secondRunCount)

        // Backup & Restore round-trip
        repo.saveBudget(BudgetEntity(name = "Monthly Cap", amountLimit = 30000.0, periodType = BudgetPeriod.MONTHLY.name))
        repo.saveSavingsGoal(SavingsGoalEntity(name = "Emergency Fund", targetAmount = 100000.0, currentAmount = 25000.0, targetDateMillis = todayMillis + 86_400_000L * 90))
        val backupJson = repo.exportFullBackupJson()

        repo.resetAllData()
        assertTrue(repo.transactionsFlow.first().isEmpty())

        val restoreResult = repo.restoreFromBackupJson(backupJson)
        assertTrue(restoreResult.isSuccess)
        assertEquals(3, repo.transactionsFlow.first().size)
        assertEquals(1, repo.budgetsFlow.first().size)
        assertEquals(1, repo.savingsGoalsFlow.first().size)

        // Verify CSV, Excel & PDF generation
        val restoredTxs = repo.transactionsFlow.first()
        val catMap = repo.categoriesFlow.first().associateBy { it.id }
        val accMap = repo.accountsFlow.first().associateBy { it.id }
        val csv = ExportManager.generateCsvContent(restoredTxs, catMap, accMap, "dd MMM yyyy")
        assertTrue(csv.contains("Broadband Bill"))
        val excel = ExportManager.generateExcelSpreadsheetXml("Test", restoredTxs, catMap, accMap, CurrencyOption.INR, "dd MMM yyyy")
        assertTrue(excel.contains("<Workbook"))
        val pdfFile = ExportManager.generatePdfReportFile(context, "Monthly Report", "Nov 2026", restoredTxs, catMap, accMap, CurrencyOption.INR, "dd MMM yyyy")
        assertTrue(pdfFile.exists() && pdfFile.length() > 100)
    }
}
