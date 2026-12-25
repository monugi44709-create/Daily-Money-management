package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

object TransactionType {
    const val EXPENSE = "EXPENSE"
    const val INCOME = "INCOME"
}

object PaymentMethod {
    val ALL = listOf("Cash", "UPI", "Bank", "Card")
}

object FamilyRelation {
    val ALL = listOf("Father", "Mother", "Brother", "Sister", "Other")
}

object BillType {
    val ALL = listOf(
        "Electricity Bill",
        "Water Bill",
        "Gas Bill",
        "Internet Bill",
        "Mobile Recharge",
        "Rent",
        "School Fees",
        "EMI",
        "Other Payments"
    )
}

@Entity(
    tableName = "categories",
    indices = [Index(value = ["name", "type"], unique = true)]
)
data class CategoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val type: String, // EXPENSE or INCOME
    val iconKey: String,
    val colorHex: Long,
    val isCustom: Boolean = false
)

@Entity(tableName = "family_members")
data class FamilyMemberEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val relation: String, // Father, Mother, Brother, Sister, Other
    val colorHex: Long,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "transactions",
    indices = [Index("dateMillis"), Index("categoryId"), Index("memberId")]
)
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val amount: Double,
    val type: String, // EXPENSE or INCOME
    val categoryId: Long,
    val categoryName: String,
    val dateMillis: Long,
    val paymentMethod: String, // Cash, UPI, Bank, Card
    val memberId: Long? = null,
    val memberName: String? = null,
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "budgets",
    indices = [Index(value = ["yearMonth", "categoryId"], unique = true)]
)
data class BudgetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val yearMonth: String, // Format "YYYY-MM"
    val categoryId: Long, // -1 for Overall Monthly Household Budget
    val categoryName: String,
    val limitAmount: Double
)

@Entity(
    tableName = "bills",
    indices = [Index("dueDateMillis"), Index("isPaid")]
)
data class BillEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val billType: String,
    val amount: Double,
    val dueDateMillis: Long,
    val isPaid: Boolean = false,
    val paidDateMillis: Long? = null,
    val isRecurringMonthly: Boolean = true,
    val reminderEnabled: Boolean = true,
    val notes: String = ""
)

@Entity(tableName = "savings_goals")
data class SavingsGoalEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val targetAmount: Double,
    val currentAmount: Double = 0.0,
    val targetDateMillis: Long? = null,
    val colorHex: Long = 0xFF0B6E4FL,
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "savings_entries",
    indices = [Index("goalId"), Index("dateMillis")]
)
data class SavingsEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val goalId: Long,
    val amount: Double,
    val isDeposit: Boolean, // true = deposit, false = withdrawal
    val dateMillis: Long,
    val notes: String = ""
)

object DefaultCategories {
    val expenses: List<CategoryEntity> = listOf(
        CategoryEntity(name = "Grocery and Ration", type = TransactionType.EXPENSE, iconKey = "shopping_basket", colorHex = 0xFF0B6E4FL),
        CategoryEntity(name = "Vegetables and Fruits", type = TransactionType.EXPENSE, iconKey = "eco", colorHex = 0xFF16A34AL),
        CategoryEntity(name = "Milk and Dairy Products", type = TransactionType.EXPENSE, iconKey = "water_drop", colorHex = 0xFF0284C7L),
        CategoryEntity(name = "Electricity Bill", type = TransactionType.EXPENSE, iconKey = "bolt", colorHex = 0xFFD97706L),
        CategoryEntity(name = "Water Bill", type = TransactionType.EXPENSE, iconKey = "opacity", colorHex = 0xFF0891B2L),
        CategoryEntity(name = "Gas Cylinder", type = TransactionType.EXPENSE, iconKey = "local_fire_department", colorHex = 0xFFEA580CL),
        CategoryEntity(name = "Internet and Wi-Fi", type = TransactionType.EXPENSE, iconKey = "wifi", colorHex = 0xFF4F46E5L),
        CategoryEntity(name = "Mobile Recharge", type = TransactionType.EXPENSE, iconKey = "smartphone", colorHex = 0xFF6366F1L),
        CategoryEntity(name = "House Rent", type = TransactionType.EXPENSE, iconKey = "home", colorHex = 0xFF0D9488L),
        CategoryEntity(name = "Home Maintenance", type = TransactionType.EXPENSE, iconKey = "handyman", colorHex = 0xFF64748BL),
        CategoryEntity(name = "Medical Expenses", type = TransactionType.EXPENSE, iconKey = "local_hospital", colorHex = 0xFFDC2626L),
        CategoryEntity(name = "Medicines", type = TransactionType.EXPENSE, iconKey = "medication", colorHex = 0xFFE11D48L),
        CategoryEntity(name = "Children's School Fees", type = TransactionType.EXPENSE, iconKey = "school", colorHex = 0xFF7C3AEDL),
        CategoryEntity(name = "Education Expenses", type = TransactionType.EXPENSE, iconKey = "menu_book", colorHex = 0xFF9333EAL),
        CategoryEntity(name = "Transportation", type = TransactionType.EXPENSE, iconKey = "directions_bus", colorHex = 0xFF0369A1L),
        CategoryEntity(name = "Petrol and Diesel", type = TransactionType.EXPENSE, iconKey = "local_gas_station", colorHex = 0xFFB45309L),
        CategoryEntity(name = "Shopping", type = TransactionType.EXPENSE, iconKey = "shopping_bag", colorHex = 0xFFDB2777L),
        CategoryEntity(name = "Clothes", type = TransactionType.EXPENSE, iconKey = "checkroom", colorHex = 0xFFC026D3L),
        CategoryEntity(name = "Kitchen Expenses", type = TransactionType.EXPENSE, iconKey = "kitchen", colorHex = 0xFF65A30DL),
        CategoryEntity(name = "Household Items", type = TransactionType.EXPENSE, iconKey = "chair", colorHex = 0xFF475569L),
        CategoryEntity(name = "Entertainment", type = TransactionType.EXPENSE, iconKey = "movie", colorHex = 0xFF8B5CF6L),
        CategoryEntity(name = "Festivals and Functions", type = TransactionType.EXPENSE, iconKey = "celebration", colorHex = 0xFFD946EFL),
        CategoryEntity(name = "Travel Expenses", type = TransactionType.EXPENSE, iconKey = "flight", colorHex = 0xFF0284C7L),
        CategoryEntity(name = "Other Expenses", type = TransactionType.EXPENSE, iconKey = "category", colorHex = 0xFF52525BL)
    )

    val incomes: List<CategoryEntity> = listOf(
        CategoryEntity(name = "Monthly Salary", type = TransactionType.INCOME, iconKey = "payments", colorHex = 0xFF059669L),
        CategoryEntity(name = "Business Income", type = TransactionType.INCOME, iconKey = "store", colorHex = 0xFF0B6E4FL),
        CategoryEntity(name = "Freelancing Income", type = TransactionType.INCOME, iconKey = "laptop", colorHex = 0xFF0284C7L),
        CategoryEntity(name = "Rental Income", type = TransactionType.INCOME, iconKey = "apartment", colorHex = 0xFF0D9488L),
        CategoryEntity(name = "Other Income", type = TransactionType.INCOME, iconKey = "savings", colorHex = 0xFF16A34AL)
    )
}
