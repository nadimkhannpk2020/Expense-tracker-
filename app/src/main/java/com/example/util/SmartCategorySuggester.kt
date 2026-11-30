package com.example.util

import com.example.data.local.CategoryEntity
import com.example.data.local.TransactionEntity
import com.example.data.model.TransactionType
import java.util.Locale

data class CategorySuggestionResult(
    val recommended: CategoryEntity?,
    val alternatives: List<CategoryEntity>,
    val matchReason: String?, // e.g. "Matched keyword", "Based on your history", or null when neutral
    val hasConfidentMatch: Boolean
)

/**
 * 100% local, zero-API intelligent category suggestion engine.
 * Combines:
 * 1. Confirmed user transaction history patterns (highest priority when exact/partial match exists).
 * 2. Local English, Hindi & Hinglish keyword rules with weighted scoring.
 * 3. Domain-related alternative category suggestions (e.g., Fuel -> Transportation, Business Expenses).
 *
 * IMPORTANT: Never guesses a category based solely on numeric amounts.
 */
object SmartCategorySuggester {

    private data class KeywordRule(
        val categoryName: String,
        val primaryKeywords: List<String>,
        val secondaryKeywords: List<String> = emptyList(),
        val relatedCategories: List<String> = emptyList()
    )

    private val expenseRules = listOf(
        KeywordRule(
            categoryName = "Food & Dining",
            primaryKeywords = listOf(
                "chai", "tea", "coffee", "lunch", "dinner", "breakfast", "snack", "snacks",
                "food", "cafe", "restaurant", "zomato", "swiggy", "pizza", "burger", "biryani",
                "khana", "nashta", "dosa", "idli", "samosa", "momos", "thali", "bakery",
                "ice cream", "juice", "canteen", "dhaba", "meal", "meals", "tiffin", "dining"
            ),
            secondaryKeywords = listOf("eat", "drink", "hotel", "sweet", "cake", "water bottle"),
            relatedCategories = listOf("Groceries", "Household Expenses", "Entertainment")
        ),
        KeywordRule(
            categoryName = "Fuel",
            primaryKeywords = listOf(
                "petrol", "diesel", "fuel", "cng", "ev charge", "ev charging", "indian oil",
                "bharat petroleum", "hpcl", "bpcl", "shell", "petrol pump", "gas station", "tank full"
            ),
            secondaryKeywords = listOf("pump", "refuel", "mileage"),
            relatedCategories = listOf("Transportation", "Business Expenses", "Travel")
        ),
        KeywordRule(
            categoryName = "Healthcare",
            primaryKeywords = listOf(
                "medicine", "medicines", "medical", "doctor", "hospital", "pharmacy", "chemist",
                "apollo", "pharmeasy", "1mg", "netmeds", "dawai", "dawa", "clinic", "dental",
                "dentist", "lab test", "blood test", "x-ray", "scan", "checkup", "tablet", "tablets",
                "syrup", "consultation", "opd", "health"
            ),
            secondaryKeywords = listOf("fever", "cold", "pain", "surgery", "pathology"),
            relatedCategories = listOf("Insurance", "Household Expenses", "Other Expenses")
        ),
        KeywordRule(
            categoryName = "Groceries",
            primaryKeywords = listOf(
                "grocery", "groceries", "vegetable", "vegetables", "sabzi", "sabji", "fruit", "fruits",
                "milk", "doodh", "bread", "eggs", "supermarket", "dmart", "blinkit", "zepto",
                "bigbasket", "instamart", "kirana", "ration", "rice", "atta", "flour", "dal",
                "oil", "spices", "masala", "butter", "paneer", "curd", "dahi", "nature's basket", "reliance fresh"
            ),
            secondaryKeywords = listOf("market", "bazaar", "provision", "daily needs"),
            relatedCategories = listOf("Food & Dining", "Household Expenses", "Shopping")
        ),
        KeywordRule(
            categoryName = "Electricity",
            primaryKeywords = listOf(
                "electricity", "electricity bill", "electric bill", "power bill", "bijli",
                "bijli bill", "bescom", "tata power", "adani electricity", "msedcl", "bses",
                "uppcl", "tneb", "inverter", "meter recharge"
            ),
            secondaryKeywords = listOf("power", "electric", "light bill"),
            relatedCategories = listOf("Household Expenses", "Rent", "Water Bill")
        ),
        KeywordRule(
            categoryName = "Entertainment",
            primaryKeywords = listOf(
                "movie", "movies", "cinema", "pvr", "inox", "bookmyshow", "netflix", "prime video",
                "hotstar", "disney", "spotify", "youtube premium", "concert", "show", "gaming",
                "game", "bowling", "arcade", "ott", "cricket match", "theatre", "theater", "picnic"
            ),
            secondaryKeywords = listOf("ticket", "tickets", "club", "party", "outing"),
            relatedCategories = listOf("Food & Dining", "Shopping", "Travel")
        ),
        KeywordRule(
            categoryName = "Education",
            primaryKeywords = listOf(
                "school", "school fees", "college", "college fees", "tuition", "tuition fees",
                "fees", "fee", "coaching", "books", "book", "notebook", "stationery", "course",
                "udemy", "coursera", "exam", "admission", "uniform", "library", "study", "class", "classes"
            ),
            secondaryKeywords = listOf("pen", "pencil", "training", "workshop", "certification"),
            relatedCategories = listOf("Business Expenses", "Shopping", "Other Expenses")
        ),
        KeywordRule(
            categoryName = "Rent",
            primaryKeywords = listOf(
                "rent", "house rent", "room rent", "flat rent", "pg rent", "hostel rent",
                "kiraya", "makan kiraya", "landlord", "society maintenance", "maintenance"
            ),
            secondaryKeywords = listOf("flat", "deposit", "brokerage", "pg"),
            relatedCategories = listOf("Household Expenses", "Electricity", "EMI / Loan")
        ),
        KeywordRule(
            categoryName = "Transportation",
            primaryKeywords = listOf(
                "metro", "auto", "rickshaw", "cab", "taxi", "uber", "ola", "rapido", "bus",
                "train", "local train", "irctc", "commute", "transit", "toll", "fastag", "parking"
            ),
            secondaryKeywords = listOf("fare", "ride", "pass", "metro card"),
            relatedCategories = listOf("Fuel", "Travel", "Business Expenses")
        ),
        KeywordRule(
            categoryName = "Water Bill",
            primaryKeywords = listOf(
                "water bill", "jal", "pani", "water can", "bisleri", "drinking water", "municipal water", "tanker"
            ),
            relatedCategories = listOf("Electricity", "Household Expenses", "Groceries")
        ),
        KeywordRule(
            categoryName = "Internet & Mobile",
            primaryKeywords = listOf(
                "internet", "wifi", "wi-fi", "broadband", "jio", "airtel", "vi", "bsnl",
                "recharge", "mobile recharge", "mobile bill", "postpaid", "prepaid", "fiber", "data pack", "dth"
            ),
            relatedCategories = listOf("Electricity", "Business Expenses", "Entertainment")
        ),
        KeywordRule(
            categoryName = "Shopping",
            primaryKeywords = listOf(
                "shopping", "clothes", "shirt", "jeans", "shoes", "footwear", "amazon", "flipkart",
                "myntra", "ajio", "meesho", "nykaa", "mall", "electronics", "gadget", "watch",
                "bag", "gift", "cosmetics", "dress", "saree", "kurta"
            ),
            relatedCategories = listOf("Groceries", "Household Expenses", "Entertainment")
        ),
        KeywordRule(
            categoryName = "Travel",
            primaryKeywords = listOf(
                "flight", "indigo", "air india", "hotel booking", "trip", "vacation", "holiday",
                "makemytrip", "goibibo", "oyo", "airbnb", "resort", "tour", "luggage", "visa"
            ),
            relatedCategories = listOf("Transportation", "Food & Dining", "Fuel")
        ),
        KeywordRule(
            categoryName = "EMI / Loan",
            primaryKeywords = listOf(
                "emi", "loan", "installment", "home loan", "car loan", "bike loan",
                "personal loan", "credit card emi", "mortgage", "repayment", "kist"
            ),
            relatedCategories = listOf("Rent", "Insurance", "Other Expenses")
        ),
        KeywordRule(
            categoryName = "Insurance",
            primaryKeywords = listOf(
                "insurance", "lic", "policy", "premium", "health insurance", "term life",
                "car insurance", "bike insurance", "mediclaim", "bima"
            ),
            relatedCategories = listOf("Healthcare", "EMI / Loan", "Other Expenses")
        ),
        KeywordRule(
            categoryName = "Business Expenses",
            primaryKeywords = listOf(
                "office", "client", "business", "software", "saas", "domain", "hosting",
                "server", "marketing", "ads", "printing", "courier", "vendor", "invoice", "supplies"
            ),
            relatedCategories = listOf("Internet & Mobile", "Transportation", "Other Expenses")
        ),
        KeywordRule(
            categoryName = "Household Expenses",
            primaryKeywords = listOf(
                "maid", "cook", "domestic help", "laundry", "ironing", "dry clean", "plumber",
                "electrician", "carpenter", "repair", "ac service", "gas cylinder", "lpg",
                "indane", "hp gas", "cleaning", "detergent", "furniture"
            ),
            relatedCategories = listOf("Groceries", "Rent", "Electricity")
        )
    )

    private val incomeRules = listOf(
        KeywordRule(
            categoryName = "Salary",
            primaryKeywords = listOf("salary", "paycheck", "vetan", "monthly pay", "stipend", "bonus", "allowance", "payroll", "wages"),
            relatedCategories = listOf("Freelancing", "Business Income", "Other Income")
        ),
        KeywordRule(
            categoryName = "Freelancing",
            primaryKeywords = listOf("freelance", "freelancing", "project", "gig", "upwork", "fiverr", "design work", "development", "consulting"),
            relatedCategories = listOf("Business Income", "Salary", "Other Income")
        ),
        KeywordRule(
            categoryName = "Business Income",
            primaryKeywords = listOf("business", "sales", "shop", "store", "client payment", "invoice paid", "revenue", "profit", "commission", "dukaan"),
            relatedCategories = listOf("Freelancing", "Other Income", "Rental Income")
        ),
        KeywordRule(
            categoryName = "Interest",
            primaryKeywords = listOf("interest", "fd interest", "rd interest", "savings interest", "bank interest", "byaj", "bond"),
            relatedCategories = listOf("Investment Returns", "Other Income")
        ),
        KeywordRule(
            categoryName = "Rental Income",
            primaryKeywords = listOf("rent received", "tenant", "rental", "kiraya mila", "house rent income", "shop rent"),
            relatedCategories = listOf("Business Income", "Other Income")
        ),
        KeywordRule(
            categoryName = "Investment Returns",
            primaryKeywords = listOf("dividend", "mutual fund", "stock", "shares", "nifty", "sip", "capital gain", "trading", "returns", "zerodha", "groww"),
            relatedCategories = listOf("Interest", "Business Income", "Other Income")
        ),
        KeywordRule(
            categoryName = "Other Income",
            primaryKeywords = listOf("cashback", "refund", "gift", "reward", "prize", "reimbursement", "subsidy"),
            relatedCategories = listOf("Interest", "Freelancing", "Business Income")
        )
    )

    /**
     * Suggests the best category + 2-3 relevant alternatives for the given description/source text.
     * Strips pure numbers/currency symbols so amounts alone NEVER trigger a random category guess.
     */
    fun suggest(
        description: String,
        source: String = "",
        type: TransactionType,
        categories: List<CategoryEntity>,
        history: List<TransactionEntity>
    ): CategorySuggestionResult {
        val typeCategories = categories.filter { it.type == type.name }
        if (typeCategories.isEmpty()) {
            return CategorySuggestionResult(null, emptyList(), null, false)
        }

        val combinedRaw = "$description $source".trim()
        // Remove numbers, currency symbols, and punctuation so amount-only inputs stay neutral
        val alphabeticText = combinedRaw
            .lowercase(Locale.getDefault())
            .replace(Regex("""[₹$€£0-9.,/:\-_]+"""), " ")
            .replace(Regex("""\s+"""), " ")
            .trim()

        val tokens = alphabeticText
            .split(" ")
            .filter { it.length >= 2 && it !in stopWords }

        // If no meaningful descriptive words entered yet, return neutral frequent/default options without claiming a match
        if (tokens.isEmpty()) {
            val frequent = mostFrequentCategories(type, typeCategories, history)
            val fallbackOrdered = (frequent + typeCategories).distinctBy { it.id }
            return CategorySuggestionResult(
                recommended = fallbackOrdered.firstOrNull(),
                alternatives = fallbackOrdered.drop(1).take(3),
                matchReason = null,
                hasConfidentMatch = false
            )
        }

        val scores = mutableMapOf<Long, Int>()
        val reasons = mutableMapOf<Long, String>()

        // 1. User confirmed transaction history pattern matching (strongest personalization signal)
        val sameTypeHistory = history.filter { it.type == type.name && it.categoryId != null }
        for (tx in sameTypeHistory) {
            val catId = tx.categoryId ?: continue
            val txText = "${tx.title} ${tx.source}".lowercase(Locale.getDefault())
            if (txText.isBlank()) continue

            if (txText.contains(alphabeticText) && alphabeticText.length >= 3) {
                scores[catId] = (scores[catId] ?: 0) + 60
                reasons.putIfAbsent(catId, "From your past entries")
            } else {
                val overlap = tokens.count { tok -> txText.contains(tok) }
                if (overlap > 0) {
                    scores[catId] = (scores[catId] ?: 0) + (overlap * 28)
                    reasons.putIfAbsent(catId, "From your past entries")
                }
            }
        }

        // 2. Direct category name or subcategory match (works for custom categories too!)
        for (cat in typeCategories) {
            val catLower = cat.name.lowercase(Locale.getDefault())
            if (alphabeticText.contains(catLower) || catLower.contains(alphabeticText)) {
                scores[cat.id] = (scores[cat.id] ?: 0) + 85
                reasons.putIfAbsent(cat.id, "Matches category name")
            } else {
                val subMatch = cat.subcategoryList().any { sub ->
                    val s = sub.lowercase(Locale.getDefault())
                    alphabeticText.contains(s) || tokens.any { tok -> s.contains(tok) && tok.length >= 3 }
                }
                if (subMatch) {
                    scores[cat.id] = (scores[cat.id] ?: 0) + 55
                    reasons.putIfAbsent(cat.id, "Matches subcategory")
                }
            }
        }

        // 3. Keyword rule dictionary scoring
        val rules = if (type == TransactionType.INCOME) incomeRules else expenseRules
        var matchedRule: KeywordRule? = null
        var highestRuleScore = 0

        for (rule in rules) {
            val cat = findCategoryByAlias(typeCategories, rule.categoryName) ?: continue
            var ruleScore = 0
            for (kw in rule.primaryKeywords) {
                if (containsWholeWordOrPhrase(alphabeticText, kw)) {
                    ruleScore += if (kw.contains(" ")) 95 else 75
                }
            }
            for (kw in rule.secondaryKeywords) {
                if (containsWholeWordOrPhrase(alphabeticText, kw)) {
                    ruleScore += 35
                }
            }
            if (ruleScore > 0) {
                scores[cat.id] = (scores[cat.id] ?: 0) + ruleScore
                reasons.putIfAbsent(cat.id, "Smart match")
                if (ruleScore > highestRuleScore) {
                    highestRuleScore = ruleScore
                    matchedRule = rule
                }
            }
        }

        val rankedByScore = scores.entries
            .sortedByDescending { it.value }
            .mapNotNull { entry -> typeCategories.firstOrNull { it.id == entry.key } }

        val topCategory = rankedByScore.firstOrNull()
        if (topCategory == null) {
            val otherCat = typeCategories.firstOrNull { it.name.contains("Other", ignoreCase = true) }
                ?: typeCategories.first()
            val alts = (mostFrequentCategories(type, typeCategories, history) + typeCategories)
                .distinctBy { it.id }
                .filter { it.id != otherCat.id }
                .take(3)
            return CategorySuggestionResult(
                recommended = otherCat,
                alternatives = alts,
                matchReason = null,
                hasConfidentMatch = false
            )
        }

        // Build 2-3 smart relevant alternatives (other scored hits + domain-related categories)
        val relatedFromRule = matchedRule?.relatedCategories.orEmpty().mapNotNull { relName ->
            findCategoryByAlias(typeCategories, relName)
        }
        val frequentFallback = mostFrequentCategories(type, typeCategories, history)
        val alternatives = (rankedByScore.drop(1) + relatedFromRule + frequentFallback + typeCategories)
            .distinctBy { it.id }
            .filter { it.id != topCategory.id }
            .take(3)

        return CategorySuggestionResult(
            recommended = topCategory,
            alternatives = alternatives,
            matchReason = reasons[topCategory.id] ?: "Smart match",
            hasConfidentMatch = true
        )
    }

    /**
     * Extracts an inline amount if the user typed e.g. "Petrol 500" or "Chai 40" in the description field.
     */
    fun extractInlineAmount(text: String): Double? {
        val match = Regex("""(?:^|\s)(?:₹|rs\.?)?\s*(\d{1,7}(?:\.\d{1,2})?)\s*$""", RegexOption.IGNORE_CASE)
            .find(text.trim())
        return match?.groupValues?.getOrNull(1)?.toDoubleOrNull()?.takeIf { it > 0.0 }
    }

    private fun mostFrequentCategories(
        type: TransactionType,
        typeCategories: List<CategoryEntity>,
        history: List<TransactionEntity>
    ): List<CategoryEntity> {
        val counts = history
            .filter { it.type == type.name && it.categoryId != null }
            .groupingBy { it.categoryId!! }
            .eachCount()
        return counts.entries
            .sortedByDescending { it.value }
            .mapNotNull { entry -> typeCategories.firstOrNull { it.id == entry.key } }
    }

    private fun containsWholeWordOrPhrase(text: String, keyword: String): Boolean {
        val escaped = Regex.escape(keyword)
        return Regex("""\b$escaped\b""", RegexOption.IGNORE_CASE).containsMatchIn(text)
    }

    private fun findCategoryByAlias(
        categories: List<CategoryEntity>,
        canonicalName: String
    ): CategoryEntity? {
        categories.firstOrNull { it.name.equals(canonicalName, ignoreCase = true) }?.let { return it }
        val aliases = categoryAliases[canonicalName] ?: emptyList()
        return categories.firstOrNull { cat ->
            aliases.any { alias -> cat.name.equals(alias, ignoreCase = true) || cat.name.contains(alias, ignoreCase = true) }
        }
    }

    private val categoryAliases = mapOf(
        "Healthcare" to listOf("Health & Medical", "Medical", "Health"),
        "Rent" to listOf("Housing / Rent", "Housing", "Rent"),
        "Groceries" to listOf("Grocery", "Groceries"),
        "Internet & Mobile" to listOf("Mobile / Internet", "Internet", "Mobile"),
        "Other Expenses" to listOf("Other", "Other Expenses")
    )

    private val stopWords = setOf(
        "rs", "inr", "rupees", "rupee", "rupaye", "rupaiye", "spent", "paid", "for", "on", "at",
        "via", "by", "from", "to", "the", "and", "aaj", "kal", "par", "pe", "me", "mein", "se",
        "kharch", "kiye", "kiya", "diya", "diye", "bill", "payment", "my", "today", "yesterday"
    )
}
