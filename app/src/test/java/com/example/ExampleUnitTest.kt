package com.example

import com.example.data.local.AccountEntity
import com.example.data.local.CategoryEntity
import com.example.data.local.RupeeFlowDatabase
import com.example.data.local.TransactionEntity
import com.example.data.model.CurrencyOption
import com.example.data.model.PaymentMethod
import com.example.data.model.TransactionType
import com.example.util.CurrencyFormatter
import com.example.util.ExportManager
import com.example.util.ReceiptOcrParser
import com.example.util.SmartCategorySuggester
import com.example.util.VoiceExpenseParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun indianCurrencyFormattingMatchesRequirement() {
        assertEquals("₹1,25,000.00", CurrencyFormatter.format(125000.0, CurrencyOption.INR))
        assertEquals("₹18,450.00", CurrencyFormatter.format(18450.0, CurrencyOption.INR))
        assertEquals("₹640.00", CurrencyFormatter.format(640.0, CurrencyOption.INR))
        val (major, minor) = CurrencyFormatter.formatSplit(18450.0, CurrencyOption.INR)
        assertEquals("₹18,450", major)
        assertEquals(".00", minor)
    }

    @Test
    fun smartCategorySuggesterMatchesAllStandardExpenseExamples() {
        val cats = RupeeFlowDatabase.defaultCategories().mapIndexed { i, c -> c.copy(id = (i + 1).toLong()) }

        val cases = listOf(
            "Chai 40" to "Food & Dining",
            "Petrol 500" to "Fuel",
            "Medicine 300" to "Healthcare",
            "Grocery 800" to "Groceries",
            "Electricity Bill 1200" to "Electricity",
            "Movie 250" to "Entertainment",
            "School Fees 2000" to "Education",
            "Rent 5000" to "Rent"
        )

        for ((input, expectedCategory) in cases) {
            val result = SmartCategorySuggester.suggest(
                description = input,
                type = TransactionType.EXPENSE,
                categories = cats,
                history = emptyList()
            )
            assertTrue("Expected confident match for '$input'", result.hasConfidentMatch)
            assertEquals("Wrong category for '$input'", expectedCategory, result.recommended?.name)
            assertTrue("Expected alternatives for '$input'", result.alternatives.isNotEmpty())
        }

        // Verify Petrol suggests Transportation / Business Expenses as alternatives
        val petrol = SmartCategorySuggester.suggest("Petrol 500", type = TransactionType.EXPENSE, categories = cats, history = emptyList())
        val altNames = petrol.alternatives.map { it.name }
        assertTrue(altNames.contains("Transportation"))
        assertTrue(altNames.contains("Business Expenses"))
    }

    @Test
    fun smartCategorySuggesterNeverGuessesFromAmountOnlyAndLearnsFromHistory() {
        val cats = RupeeFlowDatabase.defaultCategories().mapIndexed { i, c -> c.copy(id = (i + 1).toLong()) }
        val amountOnly = SmartCategorySuggester.suggest("500", type = TransactionType.EXPENSE, categories = cats, history = emptyList())
        assertFalse("Should not claim confident match on numeric amount alone", amountOnly.hasConfidentMatch)

        val businessCat = cats.first { it.name == "Business Expenses" }
        val history = listOf(
            TransactionEntity(
                id = 10,
                title = "Figma Subscription",
                amount = 1200.0,
                type = TransactionType.EXPENSE.name,
                dateMillis = System.currentTimeMillis(),
                categoryId = businessCat.id,
                accountId = 1
            )
        )
        val learned = SmartCategorySuggester.suggest("Figma renewal", type = TransactionType.EXPENSE, categories = cats, history = history)
        assertTrue(learned.hasConfidentMatch)
        assertEquals("Business Expenses", learned.recommended?.name)
    }

    @Test
    fun voiceExpenseParserHandlesEnglishAndHinglish() {
        val cats = RupeeFlowDatabase.defaultCategories().mapIndexed { i, c -> c.copy(id = (i + 1).toLong()) }

        val hinglish = VoiceExpenseParser.parse("Aaj chai par 40 rupaye kharch kiye.", cats)
        assertEquals(40.0, hinglish.amount, 0.01)
        assertEquals("Chai", hinglish.title)
        assertEquals("Food & Dining", hinglish.matchedCategoryName)
        assertEquals("Today", hinglish.dateLabel)

        val lunch = VoiceExpenseParser.parse("Spent 250 rupees on lunch via UPI", cats)
        assertEquals(250.0, lunch.amount, 0.01)
        assertEquals(TransactionType.EXPENSE, lunch.type)
        assertEquals("Food & Dining", lunch.matchedCategoryName)
        assertEquals(PaymentMethod.UPI, lunch.paymentMethod)

        val salary = VoiceExpenseParser.parse("Salary 75000 credited to bank", cats)
        assertEquals(75000.0, salary.amount, 0.01)
        assertEquals(TransactionType.INCOME, salary.type)
        assertEquals("Salary", salary.matchedCategoryName)
    }

    @Test
    fun receiptOcrParserExtractsMerchantTotalTaxAndPaymentMode() {
        val expCats = RupeeFlowDatabase.defaultCategories()
            .filter { it.type == TransactionType.EXPENSE.name }
            .mapIndexed { i, c -> c.copy(id = (i + 1).toLong()) }

        val sampleBill = """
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

        val parsed = ReceiptOcrParser.parseRawReceiptText(sampleBill, expCats)
        assertEquals("Nature's Basket", parsed.merchantName)
        assertEquals(1280.0, parsed.totalAmount, 0.01)
        assertEquals(90.0, parsed.taxAmount, 0.01)
        assertEquals(PaymentMethod.CARD, parsed.paymentMethod)
        assertTrue(parsed.recognizedItems.isNotEmpty())
    }

    @Test
    fun csvAndExcelExportersExcludeTransfersFromIncomeExpenseSummary() {
        val bank = AccountEntity(id = 1, name = "HDFC Bank", type = "SAVINGS_BANK", openingBalance = 10000.0)
        val cash = AccountEntity(id = 2, name = "Cash Wallet", type = "CASH", openingBalance = 0.0)
        val salaryCat = CategoryEntity(id = 1, name = "Salary", type = TransactionType.INCOME.name)
        val foodCat = CategoryEntity(id = 2, name = "Food & Dining", type = TransactionType.EXPENSE.name)

        val now = System.currentTimeMillis()
        val txs = listOf(
            TransactionEntity(id = 1, title = "Salary", amount = 50000.0, type = TransactionType.INCOME.name, dateMillis = now, categoryId = 1, accountId = 1),
            TransactionEntity(id = 2, title = "Lunch", amount = 450.0, type = TransactionType.EXPENSE.name, dateMillis = now, categoryId = 2, accountId = 1),
            TransactionEntity(id = 3, title = "ATM Transfer", amount = 5000.0, type = TransactionType.TRANSFER.name, dateMillis = now, accountId = 1, toAccountId = 2)
        )

        val catMap = mapOf(1L to salaryCat, 2L to foodCat)
        val accMap = mapOf(1L to bank, 2L to cash)

        val csv = ExportManager.generateCsvContent(txs, catMap, accMap, "dd MMM yyyy")
        assertTrue(csv.contains("Salary"))
        assertTrue(csv.contains("Lunch"))
        assertTrue(csv.contains("ATM Transfer"))

        val excel = ExportManager.generateExcelSpreadsheetXml("Monthly", txs, catMap, accMap, CurrencyOption.INR, "dd MMM yyyy")
        assertTrue(excel.contains("₹50,000.00"))
        assertTrue(excel.contains("₹450.00"))
        assertTrue(excel.contains("₹49,550.00"))
    }
}
