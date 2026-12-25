package com.example.ui.model

import com.example.data.local.BillEntity
import com.example.data.local.BudgetEntity
import com.example.data.local.CategoryEntity
import com.example.data.local.FamilyMemberEntity
import com.example.data.local.PreferencesManager
import com.example.data.local.SavingsEntryEntity
import com.example.data.local.SavingsGoalEntity
import com.example.data.local.TransactionEntity
import com.example.data.local.UserPreferences

enum class BottomTab(val label: String) {
    HOME("Home"),
    EXPENSES("Expenses"),
    ADD("Add"),
    REPORTS("Reports"),
    PROFILE("Profile")
}

sealed class SubScreen {
    data object Budgets : SubScreen()
    data object Bills : SubScreen()
    data object Family : SubScreen()
    data object Savings : SubScreen()
    data object Categories : SubScreen()
    data object Alerts : SubScreen()
}

enum class ReportPeriod(val label: String) {
    DAILY("Daily"),
    WEEKLY("Weekly"),
    MONTHLY("Monthly"),
    YEARLY("Yearly")
}

enum class AlertSeverity {
    INFO,
    WARNING,
    CRITICAL
}

data class SmartAlert(
    val id: String,
    val title: String,
    val message: String,
    val severity: AlertSeverity,
    val categoryLabel: String
)

data class CategorySpend(
    val categoryId: Long,
    val categoryName: String,
    val amount: Double,
    val colorHex: Long,
    val iconKey: String,
    val percentage: Float
)

data class BudgetStatus(
    val budget: BudgetEntity,
    val spent: Double,
    val remaining: Double,
    val ratio: Float // 0..N
)

data class MemberSpend(
    val member: FamilyMemberEntity,
    val totalExpense: Double,
    val totalIncome: Double,
    val transactionCount: Int
)

data class ComparisonBarPoint(
    val label: String,
    val income: Double,
    val expense: Double
)

data class DashboardSummary(
    val selectedMonth: String,
    val totalMonthlyIncome: Double,
    val totalMonthlyExpenses: Double,
    val remainingBalance: Double,
    val totalSavings: Double,
    val todayExpenses: Double,
    val thisMonthExpenses: Double,
    val pendingBillsCount: Int,
    val pendingBillsAmount: Double,
    val overallBudgetLimit: Double,
    val budgetUsagePercent: Float,
    val recentTransactions: List<TransactionEntity>,
    val topCategories: List<CategorySpend>,
    val upcomingBills: List<BillEntity>,
    val alerts: List<SmartAlert>
)

data class ReportData(
    val period: ReportPeriod,
    val periodLabel: String,
    val totalIncome: Double,
    val totalExpense: Double,
    val netSavings: Double,
    val categorySpends: List<CategorySpend>,
    val comparisonPoints: List<ComparisonBarPoint>,
    val filteredTransactions: List<TransactionEntity>
)

data class MainUiState(
    val selectedMonth: String,
    val reportPeriod: ReportPeriod,
    val categories: List<CategoryEntity>,
    val familyMembers: List<FamilyMemberEntity>,
    val transactions: List<TransactionEntity>,
    val budgets: List<BudgetEntity>,
    val bills: List<BillEntity>,
    val savingsGoals: List<SavingsGoalEntity>,
    val savingsEntries: List<SavingsEntryEntity>,
    val preferences: UserPreferences,
    val dashboard: DashboardSummary,
    val budgetStatuses: List<BudgetStatus>,
    val memberSpends: List<MemberSpend>,
    val report: ReportData,
    val smartAlerts: List<SmartAlert>
)
