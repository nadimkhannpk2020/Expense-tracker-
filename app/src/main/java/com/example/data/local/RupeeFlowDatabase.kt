package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.data.model.AccountType
import com.example.data.model.TransactionType

@Database(
    entities = [
        AccountEntity::class,
        CategoryEntity::class,
        TransactionEntity::class,
        BudgetEntity::class,
        RecurringRuleEntity::class,
        SavingsGoalEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class RupeeFlowDatabase : RoomDatabase() {
    abstract fun accountDao(): AccountDao
    abstract fun categoryDao(): CategoryDao
    abstract fun transactionDao(): TransactionDao
    abstract fun budgetDao(): BudgetDao
    abstract fun recurringRuleDao(): RecurringRuleDao
    abstract fun savingsGoalDao(): SavingsGoalDao

    companion object {
        @Volatile
        private var INSTANCE: RupeeFlowDatabase? = null

        fun getInstance(context: Context): RupeeFlowDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    RupeeFlowDatabase::class.java,
                    "rupeeflow_finance.db"
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }

        fun defaultCategories(): List<CategoryEntity> = listOf(
            // 18 Default Expense Categories
            CategoryEntity(
                name = "Food & Dining",
                type = TransactionType.EXPENSE.name,
                subcategoriesCsv = "Chai & Coffee,Restaurants,Delivery,Snacks",
                iconName = "Restaurant",
                colorHex = 0xFF006B3E,
                isDefault = true
            ),
            CategoryEntity(
                name = "Groceries",
                type = TransactionType.EXPENSE.name,
                subcategoriesCsv = "Vegetables & Fruits,Supermarket,Dairy,Daily Essentials",
                iconName = "ShoppingBasket",
                colorHex = 0xFF0D9459,
                isDefault = true
            ),
            CategoryEntity(
                name = "Transportation",
                type = TransactionType.EXPENSE.name,
                subcategoriesCsv = "Metro,Auto & Cab,Bus,Train,Parking",
                iconName = "DirectionsTransit",
                colorHex = 0xFF2563EB,
                isDefault = true
            ),
            CategoryEntity(
                name = "Fuel",
                type = TransactionType.EXPENSE.name,
                subcategoriesCsv = "Petrol,Diesel,CNG,EV Charging",
                iconName = "LocalGasStation",
                colorHex = 0xFFD97706,
                isDefault = true
            ),
            CategoryEntity(
                name = "Shopping",
                type = TransactionType.EXPENSE.name,
                subcategoriesCsv = "Clothing,Electronics,Home Decor,Gifts",
                iconName = "ShoppingBag",
                colorHex = 0xFFF59E0B,
                isDefault = true
            ),
            CategoryEntity(
                name = "Rent",
                type = TransactionType.EXPENSE.name,
                subcategoriesCsv = "House Rent,Maintenance,Society Charges",
                iconName = "Home",
                colorHex = 0xFFC92A2A,
                isDefault = true
            ),
            CategoryEntity(
                name = "Electricity",
                type = TransactionType.EXPENSE.name,
                subcategoriesCsv = "Monthly Bill,Inverter,Backup",
                iconName = "Bolt",
                colorHex = 0xFFEAB308,
                isDefault = true
            ),
            CategoryEntity(
                name = "Water Bill",
                type = TransactionType.EXPENSE.name,
                subcategoriesCsv = "Municipal Water,Drinking Water Can",
                iconName = "WaterDrop",
                colorHex = 0xFF0284C7,
                isDefault = true
            ),
            CategoryEntity(
                name = "Internet & Mobile",
                type = TransactionType.EXPENSE.name,
                subcategoriesCsv = "Broadband,Mobile Recharge,Postpaid",
                iconName = "Wifi",
                colorHex = 0xFF4F46E5,
                isDefault = true
            ),
            CategoryEntity(
                name = "Healthcare",
                type = TransactionType.EXPENSE.name,
                subcategoriesCsv = "Doctor Visit,Pharmacy,Lab Tests,Dental",
                iconName = "MedicalServices",
                colorHex = 0xFFE11D48,
                isDefault = true
            ),
            CategoryEntity(
                name = "Education",
                type = TransactionType.EXPENSE.name,
                subcategoriesCsv = "Tuition,Books,Online Courses,Certification",
                iconName = "School",
                colorHex = 0xFF7C3AED,
                isDefault = true
            ),
            CategoryEntity(
                name = "Entertainment",
                type = TransactionType.EXPENSE.name,
                subcategoriesCsv = "Movies,OTT Subscriptions,Events,Gaming",
                iconName = "Movie",
                colorHex = 0xFF9333EA,
                isDefault = true
            ),
            CategoryEntity(
                name = "Travel",
                type = TransactionType.EXPENSE.name,
                subcategoriesCsv = "Flights,Hotels,Trips,Sightseeing",
                iconName = "Flight",
                colorHex = 0xFF0891B2,
                isDefault = true
            ),
            CategoryEntity(
                name = "EMI / Loan",
                type = TransactionType.EXPENSE.name,
                subcategoriesCsv = "Home Loan,Car Loan,Personal Loan,Credit EMI",
                iconName = "AccountBalance",
                colorHex = 0xFFB91C1C,
                isDefault = true
            ),
            CategoryEntity(
                name = "Insurance",
                type = TransactionType.EXPENSE.name,
                subcategoriesCsv = "Health Insurance,Term Life,Vehicle Insurance",
                iconName = "Shield",
                colorHex = 0xFF0F766E,
                isDefault = true
            ),
            CategoryEntity(
                name = "Business Expenses",
                type = TransactionType.EXPENSE.name,
                subcategoriesCsv = "Software,Office Supplies,Client Meetings,Travel",
                iconName = "Work",
                colorHex = 0xFF334155,
                isDefault = true
            ),
            CategoryEntity(
                name = "Household Expenses",
                type = TransactionType.EXPENSE.name,
                subcategoriesCsv = "Domestic Help,Repairs,Cleaning,Laundry",
                iconName = "Chair",
                colorHex = 0xFF475569,
                isDefault = true
            ),
            CategoryEntity(
                name = "Other Expenses",
                type = TransactionType.EXPENSE.name,
                subcategoriesCsv = "Donations,Fees,Miscellaneous",
                iconName = "MoreHoriz",
                colorHex = 0xFF64748B,
                isDefault = true
            ),
            // 7 Default Income Categories
            CategoryEntity(
                name = "Salary",
                type = TransactionType.INCOME.name,
                subcategoriesCsv = "Monthly Pay,Bonus,Allowance",
                iconName = "Payments",
                colorHex = 0xFF006B3E,
                isDefault = true
            ),
            CategoryEntity(
                name = "Business Income",
                type = TransactionType.INCOME.name,
                subcategoriesCsv = "Sales,Consulting,Retainer",
                iconName = "Storefront",
                colorHex = 0xFF0D9459,
                isDefault = true
            ),
            CategoryEntity(
                name = "Freelancing",
                type = TransactionType.INCOME.name,
                subcategoriesCsv = "Projects,Design,Development,Writing",
                iconName = "Laptop",
                colorHex = 0xFF0891B2,
                isDefault = true
            ),
            CategoryEntity(
                name = "Interest",
                type = TransactionType.INCOME.name,
                subcategoriesCsv = "Savings Interest,FD Interest,Bonds",
                iconName = "TrendingUp",
                colorHex = 0xFF2563EB,
                isDefault = true
            ),
            CategoryEntity(
                name = "Rental Income",
                type = TransactionType.INCOME.name,
                subcategoriesCsv = "Residential,Commercial",
                iconName = "Apartment",
                colorHex = 0xFF7C3AED,
                isDefault = true
            ),
            CategoryEntity(
                name = "Investment Returns",
                type = TransactionType.INCOME.name,
                subcategoriesCsv = "Dividends,Mutual Funds,Stocks,Capital Gains",
                iconName = "ShowChart",
                colorHex = 0xFF059669,
                isDefault = true
            ),
            CategoryEntity(
                name = "Other Income",
                type = TransactionType.INCOME.name,
                subcategoriesCsv = "Cashback,Refunds,Gifts",
                iconName = "AttachMoney",
                colorHex = 0xFF475569,
                isDefault = true
            )
        )

        /**
         * Zero-balance starter accounts only — NO fake balances and NO fake transactions.
         */
        fun defaultAccounts(): List<AccountEntity> = listOf(
            AccountEntity(
                name = "Primary Bank / UPI",
                type = AccountType.UPI.name,
                openingBalance = 0.0,
                colorHex = 0xFF006B3E,
                iconName = "AccountBalance",
                note = "Default UPI & savings bank account"
            ),
            AccountEntity(
                name = "Cash Wallet",
                type = AccountType.CASH.name,
                openingBalance = 0.0,
                colorHex = 0xFF0D9459,
                iconName = "AccountBalanceWallet",
                note = "Physical cash on hand"
            )
        )
    }
}
