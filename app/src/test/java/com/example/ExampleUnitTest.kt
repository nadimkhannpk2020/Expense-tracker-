package com.example

import com.example.data.local.AccountEntity
import com.example.data.local.CategoryEntity
import com.example.data.local.ExpenseGroupEntity
import com.example.data.local.GroupExpenseEntity
import com.example.data.local.GroupExpenseSplitEntity
import com.example.data.local.GroupMemberEntity
import com.example.data.local.RupeeFlowDatabase
import com.example.data.local.TransactionEntity
import com.example.data.local.UdharContactEntity
import com.example.data.local.UdharTransactionEntity
import com.example.data.model.CurrencyOption
import com.example.data.model.GroupSplitMethod
import com.example.data.model.PaymentMethod
import com.example.data.model.TransactionType
import com.example.data.model.UdharTransactionType
import com.example.util.CurrencyFormatter
import com.example.util.ExportManager
import com.example.util.ReceiptOcrParser
import com.example.util.SmartCategorySuggester
import com.example.util.UdharAndGroupCalculator
import com.example.util.UdharBalanceStatus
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
            "Medicine 300" to "Health & Medical",
            "Grocery 800" to "Groceries",
            "Electricity Bill 1200" to "Electricity",
            "Movie 250" to "Entertainment",
            "School Fees 2000" to "Education",
            "Rent 5000" to "Housing / Rent"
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

    @Test
    fun udharPartialPaymentNeverMarksSettledUntilFullBalanceCleared() {
        val rahul = UdharContactEntity(id = 1, name = "Rahul", phoneNumber = "9876543210")
        val priya = UdharContactEntity(id = 2, name = "Priya", phoneNumber = "9123456789")
        val now = System.currentTimeMillis()

        // Lent 5000 to Rahul, received partial payment 2000 -> remaining 3000 YOU_GET (NOT settled)
        // Borrowed 1500 from Priya, paid back 500 -> remaining 1000 YOU_PAY (NOT settled)
        val partialTxs = listOf(
            UdharTransactionEntity(id = 1, contactId = 1, type = UdharTransactionType.LENT.name, amount = 5000.0, dateMillis = now),
            UdharTransactionEntity(id = 2, contactId = 1, type = UdharTransactionType.PAYMENT_RECEIVED.name, amount = 2000.0, dateMillis = now + 1000),
            UdharTransactionEntity(id = 3, contactId = 2, type = UdharTransactionType.BORROWED.name, amount = 1500.0, dateMillis = now),
            UdharTransactionEntity(id = 4, contactId = 2, type = UdharTransactionType.PAYMENT_GIVEN.name, amount = 500.0, dateMillis = now + 1000)
        )

        val summaries = UdharAndGroupCalculator.computeContactSummaries(listOf(rahul, priya), partialTxs)
        val rahulSummary = summaries.first { it.contact.id == 1L }
        val priyaSummary = summaries.first { it.contact.id == 2L }

        assertEquals(UdharBalanceStatus.YOU_GET, rahulSummary.status)
        assertEquals(3000.0, rahulSummary.netBalance, 0.01)
        assertEquals(3000.0, rahulSummary.outstandingReceivable, 0.01)
        assertEquals(0.0, rahulSummary.outstandingPayable, 0.01)

        assertEquals(UdharBalanceStatus.YOU_PAY, priyaSummary.status)
        assertEquals(-1000.0, priyaSummary.netBalance, 0.01)
        assertEquals(1000.0, priyaSummary.outstandingPayable, 0.01)

        val overall = UdharAndGroupCalculator.computeOverallUdharSummary(summaries)
        assertEquals(3000.0, overall.totalOutstandingReceivable, 0.01)
        assertEquals(1000.0, overall.totalOutstandingPayable, 0.01)
        assertEquals(1, overall.contactsYouGetCount)
        assertEquals(1, overall.contactsYouPayCount)
        assertEquals(0, overall.settledContactsCount)

        // Now receive remaining 3000 from Rahul -> Rahul becomes SETTLED
        val settledTxs = partialTxs + UdharTransactionEntity(
            id = 5,
            contactId = 1,
            type = UdharTransactionType.PAYMENT_RECEIVED.name,
            amount = 3000.0,
            dateMillis = now + 2000
        )
        val afterSettle = UdharAndGroupCalculator.computeContactSummaries(listOf(rahul, priya), settledTxs)
        val rahulSettled = afterSettle.first { it.contact.id == 1L }
        assertEquals(UdharBalanceStatus.SETTLED, rahulSettled.status)
        assertEquals(0.0, rahulSettled.netBalance, 0.01)

        val overallAfter = UdharAndGroupCalculator.computeOverallUdharSummary(afterSettle)
        assertEquals(0.0, overallAfter.totalOutstandingReceivable, 0.01)
        assertEquals(1000.0, overallAfter.totalOutstandingPayable, 0.01)
        assertEquals(1, overallAfter.settledContactsCount)
    }

    @Test
    fun groupSplitCalculationsHandleEqualPennyRoundingAndPercentages() {
        // Equal split of ₹100 across 3 members -> ₹33.34, ₹33.33, ₹33.33 (sums to ₹100.00 exactly)
        val equalSplits = UdharAndGroupCalculator.computeEqualSplits(100.0, listOf(1L, 2L, 3L))
        assertEquals(3, equalSplits.size)
        assertEquals(33.34, equalSplits[0].second, 0.001)
        assertEquals(33.33, equalSplits[1].second, 0.001)
        assertEquals(33.33, equalSplits[2].second, 0.001)
        assertEquals(100.0, equalSplits.sumOf { it.second }, 0.001)

        // Percentage split of ₹1000 across 50%, 30%, 20%
        val pctSplits = UdharAndGroupCalculator.computePercentageSplits(
            1000.0,
            listOf(1L to 50.0, 2L to 30.0, 3L to 20.0)
        )
        assertEquals(500.0, pctSplits[0].second, 0.01)
        assertEquals(300.0, pctSplits[1].second, 0.01)
        assertEquals(200.0, pctSplits[2].second, 0.01)
        assertEquals(1000.0, pctSplits.sumOf { it.second }, 0.01)
    }

    @Test
    fun groupSettlementSimplificationAndSettleUpCalculatesAccurately() {
        val group = ExpenseGroupEntity(id = 1, name = "Goa Trip")
        val alice = GroupMemberEntity(id = 1, groupId = 1, name = "You", isCurrentUser = true)
        val bob = GroupMemberEntity(id = 2, groupId = 1, name = "Bob")
        val charlie = GroupMemberEntity(id = 3, groupId = 1, name = "Charlie")
        val now = System.currentTimeMillis()

        // Expense 1: You paid ₹3,000 split equally (₹1,000 each) -> You +2000, Bob -1000, Charlie -1000
        // Expense 2: Bob paid ₹600 custom split (You 100, Bob 200, Charlie 300) -> You +1900, Bob -600, Charlie -1300
        val exp1 = GroupExpenseEntity(
            id = 10, groupId = 1, title = "Hotel", amount = 3000.0,
            paidByMemberId = 1, splitMethod = GroupSplitMethod.EQUAL.name, dateMillis = now
        )
        val exp2 = GroupExpenseEntity(
            id = 11, groupId = 1, title = "Dinner", amount = 600.0,
            paidByMemberId = 2, splitMethod = GroupSplitMethod.CUSTOM.name, dateMillis = now + 1000
        )
        val splits = listOf(
            GroupExpenseSplitEntity(id = 1, expenseId = 10, memberId = 1, shareAmount = 1000.0),
            GroupExpenseSplitEntity(id = 2, expenseId = 10, memberId = 2, shareAmount = 1000.0),
            GroupExpenseSplitEntity(id = 3, expenseId = 10, memberId = 3, shareAmount = 1000.0),
            GroupExpenseSplitEntity(id = 4, expenseId = 11, memberId = 1, shareAmount = 100.0),
            GroupExpenseSplitEntity(id = 5, expenseId = 11, memberId = 2, shareAmount = 200.0),
            GroupExpenseSplitEntity(id = 6, expenseId = 11, memberId = 3, shareAmount = 300.0)
        )

        val summary = UdharAndGroupCalculator.computeGroupSummaries(
            groups = listOf(group),
            allMembers = listOf(alice, bob, charlie),
            allExpenses = listOf(exp1, exp2),
            allSplits = splits
        ).first()

        assertEquals(3600.0, summary.totalGroupExpense, 0.01)
        assertFalse(summary.isFullySettled)
        assertEquals(1900.0, summary.memberBalances.first { it.member.id == 1L }.netBalance, 0.01)
        assertEquals(-600.0, summary.memberBalances.first { it.member.id == 2L }.netBalance, 0.01)
        assertEquals(-1300.0, summary.memberBalances.first { it.member.id == 3L }.netBalance, 0.01)

        // Settlements: Charlie pays You ₹1300, Bob pays You ₹600
        assertEquals(2, summary.settlements.size)
        assertEquals(3L, summary.settlements[0].fromMember.id)
        assertEquals(1L, summary.settlements[0].toMember.id)
        assertEquals(1300.0, summary.settlements[0].amount, 0.01)
        assertEquals(2L, summary.settlements[1].fromMember.id)
        assertEquals(1L, summary.settlements[1].toMember.id)
        assertEquals(600.0, summary.settlements[1].amount, 0.01)

        // Record both settlements -> totalGroupExpense stays 3600, group becomes fully settled
        val settle1 = GroupExpenseEntity(
            id = 12, groupId = 1, title = "Settlement: Charlie -> You", amount = 1300.0,
            paidByMemberId = 3, isSettlement = true, dateMillis = now + 2000
        )
        val settle2 = GroupExpenseEntity(
            id = 13, groupId = 1, title = "Settlement: Bob -> You", amount = 600.0,
            paidByMemberId = 2, isSettlement = true, dateMillis = now + 3000
        )
        val settleSplits = splits + listOf(
            GroupExpenseSplitEntity(id = 7, expenseId = 12, memberId = 1, shareAmount = 1300.0),
            GroupExpenseSplitEntity(id = 8, expenseId = 13, memberId = 1, shareAmount = 600.0)
        )

        val settledSummary = UdharAndGroupCalculator.computeGroupSummaries(
            groups = listOf(group),
            allMembers = listOf(alice, bob, charlie),
            allExpenses = listOf(exp1, exp2, settle1, settle2),
            allSplits = settleSplits
        ).first()

        assertEquals(3600.0, settledSummary.totalGroupExpense, 0.01)
        assertTrue(settledSummary.isFullySettled)
        assertTrue(settledSummary.settlements.isEmpty())
    }

    @Test
    fun equalThousandSplitDecimalPercentagesAndZeroShareWorkAccurately() {
        // ₹1,000 split equally across 3 -> ₹333.34, ₹333.33, ₹333.33 (exact ₹1,000.00 sum)
        val eq1000 = UdharAndGroupCalculator.computeEqualSplits(1000.0, listOf(1L, 2L, 3L))
        assertEquals(333.34, eq1000[0].second, 0.001)
        assertEquals(333.33, eq1000[1].second, 0.001)
        assertEquals(333.33, eq1000[2].second, 0.001)
        assertEquals(1000.0, eq1000.sumOf { it.second }, 0.001)

        // Decimal percentages (12.5%, 37.5%, 50%, 0%) on ₹1,000 -> ₹125, ₹375, ₹500, ₹0
        val decPct = UdharAndGroupCalculator.computePercentageSplits(
            1000.0,
            listOf(1L to 12.5, 2L to 37.5, 3L to 50.0, 4L to 0.0)
        )
        assertEquals(125.0, decPct[0].second, 0.01)
        assertEquals(375.0, decPct[1].second, 0.01)
        assertEquals(500.0, decPct[2].second, 0.01)
        assertEquals(0.0, decPct[3].second, 0.01)
        assertEquals(1000.0, decPct.sumOf { it.second }, 0.01)
    }

    @Test
    fun partialGroupSettlementReducesRemainingDueWithoutInflatingTotalSpent() {
        val group = ExpenseGroupEntity(id = 2, name = "Office Party")
        val you = GroupMemberEntity(id = 1, groupId = 2, name = "You", isCurrentUser = true)
        val charlie = GroupMemberEntity(id = 2, groupId = 2, name = "Charlie")
        val now = System.currentTimeMillis()

        // You paid ₹2,600 split equally -> Charlie owes You ₹1,300
        val bill = GroupExpenseEntity(
            id = 20, groupId = 2, title = "Dinner", amount = 2600.0,
            paidByMemberId = 1, splitMethod = GroupSplitMethod.EQUAL.name, dateMillis = now
        )
        val billSplits = listOf(
            GroupExpenseSplitEntity(id = 1, expenseId = 20, memberId = 1, shareAmount = 1300.0),
            GroupExpenseSplitEntity(id = 2, expenseId = 20, memberId = 2, shareAmount = 1300.0)
        )

        // Charlie pays ₹500 partial settlement
        val partialSettle = GroupExpenseEntity(
            id = 21, groupId = 2, title = "Partial Settlement: Charlie -> You", amount = 500.0,
            paidByMemberId = 2, isSettlement = true, dateMillis = now + 1000
        )
        val partialSplits = billSplits + GroupExpenseSplitEntity(
            id = 3, expenseId = 21, memberId = 1, shareAmount = 500.0
        )

        val afterPartial = UdharAndGroupCalculator.computeGroupSummaries(
            groups = listOf(group),
            allMembers = listOf(you, charlie),
            allExpenses = listOf(bill, partialSettle),
            allSplits = partialSplits
        ).first()

        assertEquals(2600.0, afterPartial.totalGroupExpense, 0.01)
        assertFalse(afterPartial.isFullySettled)
        assertEquals(1, afterPartial.settlements.size)
        assertEquals(800.0, afterPartial.settlements.first().amount, 0.01)
        assertEquals(800.0, afterPartial.memberBalances.first { it.member.id == 1L }.netBalance, 0.01)
        assertEquals(-800.0, afterPartial.memberBalances.first { it.member.id == 2L }.netBalance, 0.01)
    }
}


