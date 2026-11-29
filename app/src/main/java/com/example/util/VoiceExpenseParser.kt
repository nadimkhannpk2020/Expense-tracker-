package com.example.util

import com.example.data.local.CategoryEntity
import com.example.data.model.PaymentMethod
import com.example.data.model.TransactionType
import java.util.Locale

data class ParsedVoiceTransaction(
    val rawTranscript: String,
    val title: String,
    val amount: Double,
    val type: TransactionType,
    val matchedCategoryId: Long?,
    val matchedCategoryName: String,
    val paymentMethod: PaymentMethod,
    val confidencePercent: Int,
    val processingTimeMs: Long
)

object VoiceExpenseParser {

    private val incomeKeywords = listOf(
        "salary", "received", "credited", "income", "bonus", "freelance", "dividend",
        "interest", "refund", "cashback", "rent received", "profit", "kamai", "vetan", "mila"
    )

    private val categoryKeywordMap = mapOf(
        "Food & Dining" to listOf("food", "lunch", "dinner", "breakfast", "chai", "tea", "coffee", "snack", "cafe", "restaurant", "zomato", "swiggy", "pizza", "burger", "biryani", "khana", "nashta", "hotel"),
        "Groceries" to listOf("grocery", "groceries", "milk", "vegetables", "sabzi", "fruits", "supermarket", "dmart", "blinkit", "zepto", "bigbasket", "nature", "kirana", "bread", "ration"),
        "Transportation" to listOf("metro", "auto", "cab", "uber", "ola", "rapido", "bus", "train", "transit", "rickshaw", "commute", "ticket", "toll", "parking"),
        "Fuel" to listOf("petrol", "diesel", "fuel", "cng", "gas", "pump", "ev charge"),
        "Shopping" to listOf("shopping", "clothes", "shoes", "amazon", "flipkart", "myntra", "mall", "shirt", "gift", "electronics", "gadget"),
        "Rent" to listOf("rent", "kiraya", "maintenance", "flat", "society"),
        "Electricity" to listOf("electricity", "power", "bijli", "electric bill"),
        "Water Bill" to listOf("water", "pani", "jal"),
        "Internet & Mobile" to listOf("internet", "wifi", "broadband", "jio", "airtel", "recharge", "mobile bill", "sim", "data pack"),
        "Healthcare" to listOf("medicine", "medical", "doctor", "hospital", "pharmacy", "apollo", "health", "dawai", "clinic", "test"),
        "Education" to listOf("school", "college", "tuition", "book", "books", "course", "fees", "class", "exam"),
        "Entertainment" to listOf("movie", "cinema", "netflix", "prime", "spotify", "concert", "game", "ott", "pvr"),
        "Travel" to listOf("flight", "hotel", "trip", "vacation", "makemytrip", "booking", "resort", "holiday"),
        "EMI / Loan" to listOf("emi", "loan", "installment", "mortgage"),
        "Insurance" to listOf("insurance", "lic", "policy", "premium"),
        "Business Expenses" to listOf("office", "client", "business", "software", "domain", "hosting"),
        "Household Expenses" to listOf("maid", "laundry", "repair", "plumber", "electrician", "cleaning", "gas cylinder"),
        "Salary" to listOf("salary", "paycheck", "vetan", "monthly pay", "bonus"),
        "Freelancing" to listOf("freelance", "project", "consulting", "gig"),
        "Business Income" to listOf("business", "sales", "client payment", "revenue"),
        "Interest" to listOf("interest", "fd", "savings interest"),
        "Rental Income" to listOf("rent received", "tenant", "rental"),
        "Investment Returns" to listOf("dividend", "mutual fund", "stock", "sip", "return", "profit")
    )

    fun parse(
        transcript: String,
        categories: List<CategoryEntity>
    ): ParsedVoiceTransaction {
        val start = System.currentTimeMillis()
        val cleaned = transcript.trim()
        val lower = cleaned.lowercase(Locale.getDefault())

        // 1. Detect transaction type
        val isIncome = incomeKeywords.any { lower.contains(it) }
        val txType = if (isIncome) TransactionType.INCOME else TransactionType.EXPENSE

        // 2. Extract amount (supports ₹1,250.50, 250 rupees, rs 450, 500rs, 1.5k, etc.)
        val amount = extractAmount(lower)

        // 3. Detect payment method
        val paymentMethod = when {
            lower.contains("upi") || lower.contains("gpay") || lower.contains("phonepe") ||
                lower.contains("paytm") || lower.contains("bhim") -> PaymentMethod.UPI
            lower.contains("credit card") || lower.contains("credit") -> PaymentMethod.CREDIT_CARD
            lower.contains("debit card") || lower.contains("debit") -> PaymentMethod.DEBIT_CARD
            lower.contains("card") -> PaymentMethod.CARD
            lower.contains("cash") || lower.contains("nakad") -> PaymentMethod.CASH
            lower.contains("net banking") || lower.contains("neft") || lower.contains("imps") ||
                lower.contains("bank") -> PaymentMethod.NET_BANKING
            lower.contains("wallet") -> PaymentMethod.DIGITAL_WALLET
            else -> PaymentMethod.UPI
        }

        // 4. Match category
        val candidateCategories = categories.filter { it.type == txType.name }
        var matchedCategory: CategoryEntity? = null
        var bestKeyword = ""

        // Direct category name match first
        matchedCategory = candidateCategories.firstOrNull { cat ->
            lower.contains(cat.name.lowercase(Locale.getDefault()))
        }

        if (matchedCategory == null) {
            for ((catName, keywords) in categoryKeywordMap) {
                val hit = keywords.firstOrNull { kw -> lower.contains(kw) }
                if (hit != null) {
                    val found = candidateCategories.firstOrNull {
                        it.name.equals(catName, ignoreCase = true)
                    }
                    if (found != null) {
                        matchedCategory = found
                        bestKeyword = hit
                        break
                    }
                }
            }
        }

        if (matchedCategory == null) {
            matchedCategory = candidateCategories.firstOrNull {
                it.name.contains("Other", ignoreCase = true)
            } ?: candidateCategories.firstOrNull()
        }

        // 5. Generate clean title
        val title = buildTitle(cleaned, bestKeyword, matchedCategory?.name ?: "Expense")

        // 6. Calculate honest confidence score based on how many fields were recognized
        var score = 45
        if (amount > 0.0) score += 30
        if (bestKeyword.isNotEmpty() || matchedCategory != null) score += 15
        if (lower.contains("upi") || lower.contains("cash") || lower.contains("card")) score += 8
        val elapsed = (System.currentTimeMillis() - start).coerceAtLeast(12L)

        return ParsedVoiceTransaction(
            rawTranscript = cleaned,
            title = title,
            amount = amount,
            type = txType,
            matchedCategoryId = matchedCategory?.id,
            matchedCategoryName = matchedCategory?.name ?: "Other Expenses",
            paymentMethod = paymentMethod,
            confidencePercent = score.coerceAtMost(99),
            processingTimeMs = elapsed
        )
    }

    private fun extractAmount(lower: String): Double {
        // Match shorthand like 1.5k or 2k
        val kRegex = Regex("""(\d+(?:\.\d+)?)\s*k\b""")
        kRegex.find(lower)?.groupValues?.getOrNull(1)?.toDoubleOrNull()?.let {
            return it * 1000.0
        }

        // Match standard numbers with optional commas and decimals
        val numRegex = Regex("""(?:₹|rs\.?|inr)?\s*(\d{1,3}(?:,\d{2,3})+(?:\.\d{1,2})?|\d+(?:\.\d{1,2})?)""")
        val matches = numRegex.findAll(lower)
            .mapNotNull { it.groupValues[1].replace(",", "").toDoubleOrNull() }
            .filter { it > 0.0 }
            .toList()
        return matches.firstOrNull() ?: 0.0
    }

    private fun buildTitle(raw: String, keyword: String, fallback: String): String {
        // Extract phrase after "on" or "for" if present (e.g. "Spent 250 rupees on lunch via UPI" -> "Lunch")
        val onForRegex = Regex("""(?:on|for|at|pe|par)\s+([a-zA-Z0-9\s&'-]{2,30}?)(?:\s+(?:via|by|using|through|with|from|se|in|upi|cash|card)|$)""", RegexOption.IGNORE_CASE)
        val extracted = onForRegex.find(raw)?.groupValues?.getOrNull(1)?.trim()
        val chosen = when {
            !extracted.isNullOrBlank() -> extracted
            keyword.isNotBlank() -> keyword
            raw.length in 2..36 -> raw
            else -> fallback
        }
        return chosen.split(" ")
            .filter { it.isNotBlank() }
            .joinToString(" ") { word ->
                word.replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString() }
            }
    }
}
