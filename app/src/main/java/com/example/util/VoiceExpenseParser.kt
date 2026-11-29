package com.example.util

import com.example.data.local.CategoryEntity
import com.example.data.local.TransactionEntity
import com.example.data.model.PaymentMethod
import com.example.data.model.TransactionType
import java.util.Calendar
import java.util.Locale

data class ParsedVoiceTransaction(
    val rawTranscript: String,
    val title: String,
    val amount: Double,
    val type: TransactionType,
    val dateMillis: Long,
    val dateLabel: String,
    val matchedCategoryId: Long?,
    val matchedCategoryName: String,
    val alternativeCategories: List<CategoryEntity> = emptyList(),
    val paymentMethod: PaymentMethod,
    val confidencePercent: Int,
    val processingTimeMs: Long
)

object VoiceExpenseParser {

    private val incomeKeywords = listOf(
        "salary", "received", "credited", "income", "bonus", "freelance", "dividend",
        "interest", "refund", "cashback", "rent received", "profit", "kamai", "vetan", "mila", "mile"
    )

    fun parse(
        transcript: String,
        categories: List<CategoryEntity>,
        history: List<TransactionEntity> = emptyList()
    ): ParsedVoiceTransaction {
        val start = System.currentTimeMillis()
        val cleaned = transcript.trim()
        val lower = cleaned.lowercase(Locale.getDefault())

        // 1. Detect transaction type
        val isIncome = incomeKeywords.any { lower.contains(it) }
        val txType = if (isIncome) TransactionType.INCOME else TransactionType.EXPENSE

        // 2. Extract amount (supports ₹1,250.50, 250 rupees, 40 rupaye, rs 450, 1.5k, etc.)
        val amount = extractAmount(lower)

        // 3. Detect relative date (Today / Aaj, Yesterday / Kal)
        val (dateMillis, dateLabel) = extractRelativeDate(lower)

        // 4. Detect payment method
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

        // 5. Smart local category suggestion using SmartCategorySuggester (history + Hinglish/English keywords)
        val suggestion = SmartCategorySuggester.suggest(
            description = cleaned,
            type = txType,
            categories = categories,
            history = history
        )
        val matchedCategory = suggestion.recommended

        // 6. Clean description/title extraction (handles English & Hinglish like "Aaj chai par 40 rupaye kharch kiye.")
        val title = buildCleanDescription(cleaned, matchedCategory?.name ?: txType.label)

        // 7. Confidence score
        var score = 45
        if (amount > 0.0) score += 28
        if (suggestion.hasConfidentMatch) score += 18
        if (lower.contains("upi") || lower.contains("cash") || lower.contains("card")) score += 7
        val elapsed = (System.currentTimeMillis() - start).coerceAtLeast(10L)

        return ParsedVoiceTransaction(
            rawTranscript = cleaned,
            title = title,
            amount = amount,
            type = txType,
            dateMillis = dateMillis,
            dateLabel = dateLabel,
            matchedCategoryId = matchedCategory?.id,
            matchedCategoryName = matchedCategory?.name ?: if (txType == TransactionType.INCOME) "Other Income" else "Other Expenses",
            alternativeCategories = suggestion.alternatives,
            paymentMethod = paymentMethod,
            confidencePercent = score.coerceAtMost(99),
            processingTimeMs = elapsed
        )
    }

    private fun extractRelativeDate(lower: String): Pair<Long, String> {
        val now = System.currentTimeMillis()
        return when {
            Regex("""\b(yesterday|kal)\b""").containsMatchIn(lower) -> {
                val cal = Calendar.getInstance().apply {
                    timeInMillis = now
                    add(Calendar.DAY_OF_YEAR, -1)
                }
                cal.timeInMillis to "Yesterday"
            }
            else -> now to "Today"
        }
    }

    private fun extractAmount(lower: String): Double {
        val kRegex = Regex("""(\d+(?:\.\d+)?)\s*k\b""")
        kRegex.find(lower)?.groupValues?.getOrNull(1)?.toDoubleOrNull()?.let {
            return it * 1000.0
        }

        val numRegex = Regex("""(?:₹|rs\.?|inr)?\s*(\d{1,3}(?:,\d{2,3})+(?:\.\d{1,2})?|\d+(?:\.\d{1,2})?)""")
        val matches = numRegex.findAll(lower)
            .mapNotNull { it.groupValues[1].replace(",", "").toDoubleOrNull() }
            .filter { it > 0.0 }
            .toList()
        return matches.firstOrNull() ?: 0.0
    }

    private fun buildCleanDescription(raw: String, fallback: String): String {
        // Pattern 1: Hinglish "... <item> par/pe <amount> rupaye ..." e.g. "Aaj chai par 40 rupaye kharch kiye"
        val hinglishParRegex = Regex(
            """(?:aaj|kal|today|yesterday)?\s*([a-zA-Z][a-zA-Z0-9\s&'-]{1,28}?)\s+(?:par|pe|ke\s+liye|ka|ki|ke)\s+(?:₹|rs\.?)?\s*\d""",
            RegexOption.IGNORE_CASE
        )
        hinglishParRegex.find(raw)?.groupValues?.getOrNull(1)?.trim()?.takeIf { it.isNotBlank() }?.let {
            return toTitleCase(it)
        }

        // Pattern 2: English "... on/for/at <item> (via/by/using ...)" e.g. "Spent 250 rupees on lunch via UPI"
        val englishOnForRegex = Regex(
            """(?:on|for|at)\s+([a-zA-Z0-9\s&'-]{2,30}?)(?:\s+(?:via|by|using|through|with|from|se|in|upi|cash|card|today|yesterday)|[.,!?]|$)""",
            RegexOption.IGNORE_CASE
        )
        englishOnForRegex.find(raw)?.groupValues?.getOrNull(1)?.trim()?.takeIf { it.isNotBlank() }?.let {
            return toTitleCase(it)
        }

        // Pattern 3: Strip filler words, numbers, payment words and keep core noun(s)
        val fillerWords = setOf(
            "aaj", "kal", "today", "yesterday", "spent", "paid", "spend", "pay", "bought", "received",
            "credited", "got", "rupees", "rupee", "rupaye", "rupaiye", "rs", "inr", "kharch", "kiye",
            "kiya", "diya", "diye", "par", "pe", "me", "mein", "se", "on", "for", "at", "via", "by",
            "using", "with", "from", "to", "in", "upi", "cash", "card", "credit", "debit", "bank",
            "gpay", "phonepe", "paytm", "wallet", "my", "the", "a", "an", "mila", "mile"
        )
        val coreWords = raw
            .replace(Regex("""[₹.,!?]"""), " ")
            .replace(Regex("""\b\d+(?:\.\d+)?k?\b""", RegexOption.IGNORE_CASE), " ")
            .split(Regex("""\s+"""))
            .filter { w -> w.isNotBlank() && w.lowercase(Locale.getDefault()) !in fillerWords }
            .take(4)

        val chosen = if (coreWords.isNotEmpty()) coreWords.joinToString(" ") else fallback
        return toTitleCase(chosen)
    }

    private fun toTitleCase(text: String): String =
        text.split(" ")
            .filter { it.isNotBlank() }
            .joinToString(" ") { word ->
                word.replaceFirstChar {
                    if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString()
                }
            }
}
