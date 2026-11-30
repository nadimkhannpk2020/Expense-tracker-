package com.example.data.model

enum class TransactionType(val label: String) {
    EXPENSE("Expense"),
    INCOME("Income"),
    TRANSFER("Transfer")
}

enum class UdharTransactionType(val label: String, val shortLabel: String) {
    LENT("Lent Money", "Lent"),
    BORROWED("Borrowed Money", "Borrowed"),
    PAYMENT_RECEIVED("Payment Received", "Received"),
    PAYMENT_GIVEN("Payment Given", "Paid Back")
}

enum class GroupSplitMethod(val label: String) {
    EQUAL("Equally"),
    CUSTOM("Custom Amount"),
    PERCENTAGE("Percentage")
}

enum class AccountType(val label: String) {
    CASH("Cash"),
    SAVINGS_BANK("Savings Bank"),
    CURRENT_ACCOUNT("Current Account"),
    CREDIT_CARD("Credit Card"),
    DEBIT_CARD("Debit Card"),
    UPI("UPI"),
    DIGITAL_WALLET("Digital Wallet"),
    OTHER("Other Account")
}

enum class PaymentMethod(val label: String, val shortLabel: String) {
    CASH("Cash", "Cash"),
    UPI("UPI", "UPI"),
    BANK_TRANSFER("Bank Transfer", "Bank Transfer"),
    CARD("Card", "Card"),
    CHEQUE("Cheque", "Cheque"),
    CREDIT_CARD("Credit Card", "Credit"),
    DEBIT_CARD("Debit Card", "Debit"),
    NET_BANKING("Net Banking", "Bank"),
    DIGITAL_WALLET("Digital Wallet", "Wallet"),
    OTHER("Other", "Other");

    companion object {
        val standardOptions: List<PaymentMethod> = listOf(
            CASH,
            UPI,
            BANK_TRANSFER,
            CARD,
            CHEQUE,
            OTHER
        )
    }
}

enum class BudgetPeriod(val label: String) {
    MONTHLY("Monthly"),
    WEEKLY("Weekly"),
    CUSTOM("Custom Period")
}

enum class RecurrenceFrequency(val label: String) {
    DAILY("Daily"),
    WEEKLY("Weekly"),
    MONTHLY("Monthly"),
    YEARLY("Yearly"),
    CUSTOM_DAYS("Custom")
}

enum class DateFilterRange(val label: String) {
    TODAY("Today"),
    THIS_WEEK("This Week"),
    THIS_MONTH("This Month"),
    LAST_MONTH("Last Month"),
    THIS_YEAR("This Year"),
    CUSTOM("Custom Range"),
    ALL_TIME("All Time")
}

enum class CurrencyOption(
    val code: String,
    val symbol: String,
    val displayName: String,
    val useIndianGrouping: Boolean
) {
    INR("INR", "₹", "Indian Rupee (₹)", true),
    USD("USD", "$", "US Dollar ($)", false),
    EUR("EUR", "€", "Euro (€)", false),
    GBP("GBP", "£", "British Pound (£)", false),
    AED("AED", "AED ", "UAE Dirham (AED)", false),
    SGD("SGD", "S$", "Singapore Dollar (S$)", false);

    companion object {
        fun fromCode(code: String): CurrencyOption =
            entries.firstOrNull { it.code == code } ?: INR
    }
}

enum class DateFormatOption(val pattern: String, val example: String) {
    DD_MMM_YYYY("dd MMM yyyy", "28 Nov 2026"),
    DD_MM_YYYY("dd/MM/yyyy", "28/11/2026"),
    YYYY_MM_DD("yyyy-MM-dd", "2026-11-28"),
    MM_DD_YYYY("MM/dd/yyyy", "11/28/2026");

    companion object {
        fun fromPattern(pattern: String): DateFormatOption =
            entries.firstOrNull { it.pattern == pattern } ?: DD_MMM_YYYY
    }
}

enum class FinancialYearStart(val monthIndex: Int, val label: String) {
    APRIL(3, "April – March (India FY)"),
    JANUARY(0, "January – December");

    companion object {
        fun fromName(name: String): FinancialYearStart =
            entries.firstOrNull { it.name == name } ?: APRIL
    }
}

enum class SortOption(val label: String) {
    DATE_DESC("Newest First"),
    DATE_ASC("Oldest First"),
    AMOUNT_DESC("Highest Amount"),
    AMOUNT_ASC("Lowest Amount")
}

enum class ReportType(val label: String) {
    MONTHLY_EXPENSE("Monthly Expense"),
    MONTHLY_INCOME("Monthly Income"),
    ANNUAL_EXPENSE("Annual Expense"),
    ANNUAL_INCOME("Annual Income"),
    CATEGORY_EXPENSE("Category-wise Expense"),
    INCOME_SOURCE("Income Source"),
    DAILY_TRANSACTION("Daily Transactions"),
    UDHAR_OUTSTANDING("Udhar Outstanding"),
    CONTACT_LEDGER("Contact-wise Ledger"),
    GROUP_SETTLEMENT("Group Settlement"),
    BUDGET_UTILIZATION("Budget Utilisation"),
    CUSTOM("Custom Range")
}
