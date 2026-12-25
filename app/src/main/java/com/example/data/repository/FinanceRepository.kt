package com.example.data.repository

import androidx.room.withTransaction
import com.example.data.local.AppDatabase
import com.example.data.local.BillEntity
import com.example.data.local.BudgetEntity
import com.example.data.local.CategoryEntity
import com.example.data.local.DefaultCategories
import com.example.data.local.FamilyMemberEntity
import com.example.data.local.SavingsEntryEntity
import com.example.data.local.SavingsGoalEntity
import com.example.data.local.TransactionEntity
import kotlinx.coroutines.flow.Flow
import org.json.JSONArray
import org.json.JSONObject

class FinanceRepository(private val db: AppDatabase) {
    private val categoryDao = db.categoryDao()
    private val familyDao = db.familyMemberDao()
    private val txDao = db.transactionDao()
    private val budgetDao = db.budgetDao()
    private val billDao = db.billDao()
    private val savingsDao = db.savingsDao()

    val categories: Flow<List<CategoryEntity>> = categoryDao.observeAll()
    val familyMembers: Flow<List<FamilyMemberEntity>> = familyDao.observeAll()
    val transactions: Flow<List<TransactionEntity>> = txDao.observeAll()
    val budgets: Flow<List<BudgetEntity>> = budgetDao.observeAll()
    val bills: Flow<List<BillEntity>> = billDao.observeAll()
    val savingsGoals: Flow<List<SavingsGoalEntity>> = savingsDao.observeGoals()
    val savingsEntries: Flow<List<SavingsEntryEntity>> = savingsDao.observeEntries()

    suspend fun ensureDefaultCategories() {
        val current = categoryDao.getAllSnapshot()
        if (current.isEmpty()) {
            categoryDao.insertAll(DefaultCategories.expenses + DefaultCategories.incomes)
        }
    }

    // Transactions
    suspend fun addTransaction(tx: TransactionEntity): Long = txDao.insert(tx)
    suspend fun updateTransaction(tx: TransactionEntity) = txDao.update(tx)
    suspend fun deleteTransaction(tx: TransactionEntity) = txDao.delete(tx)

    // Categories
    suspend fun addCategory(cat: CategoryEntity): Long = categoryDao.insert(cat)
    suspend fun deleteCategory(cat: CategoryEntity) {
        if (cat.isCustom) categoryDao.delete(cat)
    }

    // Family Members
    suspend fun addFamilyMember(member: FamilyMemberEntity): Long = familyDao.insert(member)
    suspend fun updateFamilyMember(member: FamilyMemberEntity) = familyDao.update(member)
    suspend fun deleteFamilyMember(member: FamilyMemberEntity) = familyDao.delete(member)

    // Budgets
    suspend fun upsertBudget(budget: BudgetEntity): Long = budgetDao.upsert(budget)
    suspend fun deleteBudget(budget: BudgetEntity) = budgetDao.delete(budget)

    // Bills
    suspend fun addBill(bill: BillEntity): Long = billDao.insert(bill)
    suspend fun updateBill(bill: BillEntity) = billDao.update(bill)
    suspend fun deleteBill(bill: BillEntity) = billDao.delete(bill)

    // Savings
    suspend fun addSavingsGoal(goal: SavingsGoalEntity): Long = savingsDao.insertGoal(goal)
    suspend fun updateSavingsGoal(goal: SavingsGoalEntity) = savingsDao.updateGoal(goal)
    suspend fun deleteSavingsGoal(goal: SavingsGoalEntity) = db.withTransaction {
        savingsDao.deleteEntriesForGoal(goal.id)
        savingsDao.deleteGoal(goal)
    }

    suspend fun recordSavingsMovement(
        goal: SavingsGoalEntity,
        amount: Double,
        isDeposit: Boolean,
        dateMillis: Long,
        notes: String
    ): Result<Unit> = runCatching {
        require(amount > 0.0) { "Amount must be greater than zero" }
        val newAmount = if (isDeposit) goal.currentAmount + amount else goal.currentAmount - amount
        require(newAmount >= 0.0) { "Cannot withdraw more than the saved amount" }
        db.withTransaction {
            savingsDao.insertEntry(
                SavingsEntryEntity(
                    goalId = goal.id,
                    amount = amount,
                    isDeposit = isDeposit,
                    dateMillis = dateMillis,
                    notes = notes
                )
            )
            savingsDao.updateGoal(goal.copy(currentAmount = newAmount))
        }
    }

    // Full Clear
    suspend fun clearAllUserData() = db.withTransaction {
        txDao.clearAll()
        budgetDao.clearAll()
        billDao.clearAll()
        savingsDao.clearEntries()
        savingsDao.clearGoals()
        familyDao.clearAll()
        categoryDao.deleteCustomCategories()
        categoryDao.insertAll(DefaultCategories.expenses + DefaultCategories.incomes)
    }

    // Backup to JSON
    suspend fun exportBackupJson(): String {
        val root = JSONObject()
        root.put("app", "HomeMoneyManager")
        root.put("version", 1)
        root.put("exportedAt", System.currentTimeMillis())

        val catsArr = JSONArray()
        categoryDao.getAllSnapshot().forEach { c ->
            catsArr.put(JSONObject().apply {
                put("id", c.id)
                put("name", c.name)
                put("type", c.type)
                put("iconKey", c.iconKey)
                put("colorHex", c.colorHex)
                put("isCustom", c.isCustom)
            })
        }
        root.put("categories", catsArr)

        val membersArr = JSONArray()
        familyDao.getAllSnapshot().forEach { m ->
            membersArr.put(JSONObject().apply {
                put("id", m.id)
                put("name", m.name)
                put("relation", m.relation)
                put("colorHex", m.colorHex)
                put("createdAt", m.createdAt)
            })
        }
        root.put("familyMembers", membersArr)

        val txArr = JSONArray()
        txDao.getAllSnapshot().forEach { t ->
            txArr.put(JSONObject().apply {
                put("id", t.id)
                put("title", t.title)
                put("amount", t.amount)
                put("type", t.type)
                put("categoryId", t.categoryId)
                put("categoryName", t.categoryName)
                put("dateMillis", t.dateMillis)
                put("paymentMethod", t.paymentMethod)
                put("memberId", t.memberId ?: JSONObject.NULL)
                put("memberName", t.memberName ?: JSONObject.NULL)
                put("notes", t.notes)
                put("createdAt", t.createdAt)
            })
        }
        root.put("transactions", txArr)

        val budgetArr = JSONArray()
        budgetDao.getAllSnapshot().forEach { b ->
            budgetArr.put(JSONObject().apply {
                put("id", b.id)
                put("yearMonth", b.yearMonth)
                put("categoryId", b.categoryId)
                put("categoryName", b.categoryName)
                put("limitAmount", b.limitAmount)
            })
        }
        root.put("budgets", budgetArr)

        val billArr = JSONArray()
        billDao.getAllSnapshot().forEach { b ->
            billArr.put(JSONObject().apply {
                put("id", b.id)
                put("title", b.title)
                put("billType", b.billType)
                put("amount", b.amount)
                put("dueDateMillis", b.dueDateMillis)
                put("isPaid", b.isPaid)
                put("paidDateMillis", b.paidDateMillis ?: JSONObject.NULL)
                put("isRecurringMonthly", b.isRecurringMonthly)
                put("reminderEnabled", b.reminderEnabled)
                put("notes", b.notes)
            })
        }
        root.put("bills", billArr)

        val goalsArr = JSONArray()
        savingsDao.getGoalsSnapshot().forEach { g ->
            goalsArr.put(JSONObject().apply {
                put("id", g.id)
                put("title", g.title)
                put("targetAmount", g.targetAmount)
                put("currentAmount", g.currentAmount)
                put("targetDateMillis", g.targetDateMillis ?: JSONObject.NULL)
                put("colorHex", g.colorHex)
                put("notes", g.notes)
                put("createdAt", g.createdAt)
            })
        }
        root.put("savingsGoals", goalsArr)

        val entriesArr = JSONArray()
        savingsDao.getEntriesSnapshot().forEach { e ->
            entriesArr.put(JSONObject().apply {
                put("id", e.id)
                put("goalId", e.goalId)
                put("amount", e.amount)
                put("isDeposit", e.isDeposit)
                put("dateMillis", e.dateMillis)
                put("notes", e.notes)
            })
        }
        root.put("savingsEntries", entriesArr)

        return root.toString(2)
    }

    // Restore from JSON
    suspend fun restoreBackupJson(json: String): Result<Int> = runCatching {
        val root = JSONObject(json)
        require(root.optString("app") == "HomeMoneyManager") {
            "Invalid backup file format"
        }

        val customCats = mutableListOf<CategoryEntity>()
        root.optJSONArray("categories")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                if (o.optBoolean("isCustom", false)) {
                    customCats.add(
                        CategoryEntity(
                            name = o.getString("name"),
                            type = o.getString("type"),
                            iconKey = o.optString("iconKey", "category"),
                            colorHex = o.optLong("colorHex", 0xFF0B6E4FL),
                            isCustom = true
                        )
                    )
                }
            }
        }

        val members = mutableListOf<FamilyMemberEntity>()
        root.optJSONArray("familyMembers")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                members.add(
                    FamilyMemberEntity(
                        id = o.optLong("id", 0),
                        name = o.getString("name"),
                        relation = o.getString("relation"),
                        colorHex = o.optLong("colorHex", 0xFF0B6E4FL),
                        createdAt = o.optLong("createdAt", System.currentTimeMillis())
                    )
                )
            }
        }

        val txs = mutableListOf<TransactionEntity>()
        root.optJSONArray("transactions")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                txs.add(
                    TransactionEntity(
                        id = o.optLong("id", 0),
                        title = o.getString("title"),
                        amount = o.getDouble("amount"),
                        type = o.getString("type"),
                        categoryId = o.optLong("categoryId", 0),
                        categoryName = o.getString("categoryName"),
                        dateMillis = o.getLong("dateMillis"),
                        paymentMethod = o.optString("paymentMethod", "Cash"),
                        memberId = if (o.isNull("memberId")) null else o.optLong("memberId"),
                        memberName = if (o.isNull("memberName")) null else o.optString("memberName"),
                        notes = o.optString("notes", ""),
                        createdAt = o.optLong("createdAt", System.currentTimeMillis())
                    )
                )
            }
        }

        val budgets = mutableListOf<BudgetEntity>()
        root.optJSONArray("budgets")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                budgets.add(
                    BudgetEntity(
                        id = o.optLong("id", 0),
                        yearMonth = o.getString("yearMonth"),
                        categoryId = o.getLong("categoryId"),
                        categoryName = o.getString("categoryName"),
                        limitAmount = o.getDouble("limitAmount")
                    )
                )
            }
        }

        val bills = mutableListOf<BillEntity>()
        root.optJSONArray("bills")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                bills.add(
                    BillEntity(
                        id = o.optLong("id", 0),
                        title = o.getString("title"),
                        billType = o.getString("billType"),
                        amount = o.getDouble("amount"),
                        dueDateMillis = o.getLong("dueDateMillis"),
                        isPaid = o.optBoolean("isPaid", false),
                        paidDateMillis = if (o.isNull("paidDateMillis")) null else o.optLong("paidDateMillis"),
                        isRecurringMonthly = o.optBoolean("isRecurringMonthly", true),
                        reminderEnabled = o.optBoolean("reminderEnabled", true),
                        notes = o.optString("notes", "")
                    )
                )
            }
        }

        val goals = mutableListOf<SavingsGoalEntity>()
        root.optJSONArray("savingsGoals")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                goals.add(
                    SavingsGoalEntity(
                        id = o.optLong("id", 0),
                        title = o.getString("title"),
                        targetAmount = o.getDouble("targetAmount"),
                        currentAmount = o.optDouble("currentAmount", 0.0),
                        targetDateMillis = if (o.isNull("targetDateMillis")) null else o.optLong("targetDateMillis"),
                        colorHex = o.optLong("colorHex", 0xFF0B6E4FL),
                        notes = o.optString("notes", ""),
                        createdAt = o.optLong("createdAt", System.currentTimeMillis())
                    )
                )
            }
        }

        val entries = mutableListOf<SavingsEntryEntity>()
        root.optJSONArray("savingsEntries")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                entries.add(
                    SavingsEntryEntity(
                        id = o.optLong("id", 0),
                        goalId = o.getLong("goalId"),
                        amount = o.getDouble("amount"),
                        isDeposit = o.optBoolean("isDeposit", true),
                        dateMillis = o.getLong("dateMillis"),
                        notes = o.optString("notes", "")
                    )
                )
            }
        }

        db.withTransaction {
            txDao.clearAll()
            budgetDao.clearAll()
            billDao.clearAll()
            savingsDao.clearEntries()
            savingsDao.clearGoals()
            familyDao.clearAll()
            categoryDao.deleteCustomCategories()
            categoryDao.insertAll(DefaultCategories.expenses + DefaultCategories.incomes)
            if (customCats.isNotEmpty()) categoryDao.insertAll(customCats)
            if (members.isNotEmpty()) familyDao.insertAll(members)
            if (txs.isNotEmpty()) txDao.insertAll(txs)
            if (budgets.isNotEmpty()) budgetDao.insertAll(budgets)
            if (bills.isNotEmpty()) billDao.insertAll(bills)
            if (goals.isNotEmpty()) savingsDao.insertGoals(goals)
            if (entries.isNotEmpty()) savingsDao.insertEntries(entries)
        }

        txs.size + bills.size + goals.size + budgets.size + members.size
    }
}
