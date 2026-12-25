package com.example.ui.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.HomeMoneyApp
import com.example.data.local.BillEntity
import com.example.data.local.BudgetEntity
import com.example.data.local.CategoryEntity
import com.example.data.local.FamilyMemberEntity
import com.example.data.local.PreferencesManager
import com.example.data.local.SavingsEntryEntity
import com.example.data.local.SavingsGoalEntity
import com.example.data.local.TransactionEntity
import com.example.data.local.TransactionType
import com.example.data.local.UserPreferences
import com.example.data.repository.FinanceRepository
import com.example.ui.model.AlertSeverity
import com.example.ui.model.BudgetStatus
import com.example.ui.model.CategorySpend
import com.example.ui.model.ComparisonBarPoint
import com.example.ui.model.DashboardSummary
import com.example.ui.model.MainUiState
import com.example.ui.model.MemberSpend
import com.example.ui.model.ReportData
import com.example.ui.model.ReportPeriod
import com.example.ui.model.SmartAlert
import com.example.ui.theme.ThemeMode
import com.example.util.ExportManager
import com.example.util.Formatters
import com.example.util.NotificationHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Calendar

data class CombinedDbSnapshot(
    val categories: List<CategoryEntity> = emptyList(),
    val members: List<FamilyMemberEntity> = emptyList(),
    val transactions: List<TransactionEntity> = emptyList(),
    val budgets: List<BudgetEntity> = emptyList(),
    val bills: List<BillEntity> = emptyList(),
    val goals: List<SavingsGoalEntity> = emptyList(),
    val savingsEntries: List<SavingsEntryEntity> = emptyList()
)

class FinanceViewModel(
    application: Application,
    private val repository: FinanceRepository,
    private val preferencesManager: PreferencesManager
) : AndroidViewModel(application) {

    private val _selectedMonth = MutableStateFlow(Formatters.currentYearMonth())
    private val _reportPeriod = MutableStateFlow(ReportPeriod.MONTHLY)

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    init {
        viewModelScope.launch {
            repository.ensureDefaultCategories()
        }
    }

    private val dbSnapshot = combine(
        repository.categories,
        repository.familyMembers,
        repository.transactions,
        repository.budgets,
        repository.bills
    ) { categories, members, txs, budgets, bills ->
        CombinedDbSnapshot(categories, members, txs, budgets, bills)
    }.combine(
        combine(repository.savingsGoals, repository.savingsEntries) { goals, entries -> goals to entries }
    ) { base, (goals, entries) ->
        base.copy(goals = goals, savingsEntries = entries)
    }

    val uiState: StateFlow<MainUiState> = combine(
        dbSnapshot,
        preferencesManager.preferencesFlow,
        _selectedMonth,
        _reportPeriod
    ) { db, prefs, selectedMonth, reportPeriod ->
        buildMainUiState(db, prefs, selectedMonth, reportPeriod)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = buildMainUiState(
            CombinedDbSnapshot(),
            UserPreferences(),
            Formatters.currentYearMonth(),
            ReportPeriod.MONTHLY
        )
    )

    fun shiftMonth(delta: Int) {
        _selectedMonth.value = Formatters.shiftYearMonth(_selectedMonth.value, delta)
    }

    fun setMonth(yearMonth: String) {
        _selectedMonth.value = yearMonth
    }

    fun setReportPeriod(period: ReportPeriod) {
        _reportPeriod.value = period
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { preferencesManager.setThemeMode(mode) }
    }

    fun setFamilyName(name: String) {
        viewModelScope.launch {
            preferencesManager.setFamilyName(name)
            _messages.tryEmit("Family name updated")
        }
    }

    fun setBudgetAlertsEnabled(enabled: Boolean) {
        viewModelScope.launch { preferencesManager.setBudgetAlertsEnabled(enabled) }
    }

    fun setBillRemindersEnabled(enabled: Boolean) {
        viewModelScope.launch { preferencesManager.setBillRemindersEnabled(enabled) }
    }

    fun setDailySummaryEnabled(enabled: Boolean) {
        viewModelScope.launch { preferencesManager.setDailySummaryEnabled(enabled) }
    }

    fun saveTransaction(tx: TransactionEntity, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            if (tx.id == 0L) {
                repository.addTransaction(tx)
                _messages.tryEmit(
                    if (tx.type == TransactionType.EXPENSE) "Expense saved" else "Income added"
                )
                if (tx.type == TransactionType.EXPENSE) {
                    maybeNotifyBudgetThreshold(tx)
                }
            } else {
                repository.updateTransaction(tx)
                _messages.tryEmit("Transaction updated")
            }
            onSuccess()
        }
    }

    fun deleteTransaction(tx: TransactionEntity) {
        viewModelScope.launch {
            repository.deleteTransaction(tx)
            _messages.tryEmit("Transaction deleted")
        }
    }

    fun addCustomCategory(
        name: String,
        type: String,
        iconKey: String,
        colorHex: Long,
        onResult: (Boolean) -> Unit = {}
    ) {
        viewModelScope.launch {
            val clean = name.trim()
            if (clean.isEmpty()) {
                _messages.tryEmit("Enter a category name")
                onResult(false)
                return@launch
            }
            val result = runCatching {
                repository.addCategory(
                    CategoryEntity(
                        name = clean,
                        type = type,
                        iconKey = iconKey,
                        colorHex = colorHex,
                        isCustom = true
                    )
                )
            }
            if (result.isSuccess) {
                _messages.tryEmit("Category \"$clean\" added")
                onResult(true)
            } else {
                _messages.tryEmit("Category already exists")
                onResult(false)
            }
        }
    }

    fun deleteCustomCategory(category: CategoryEntity) {
        viewModelScope.launch {
            repository.deleteCategory(category)
            _messages.tryEmit("Custom category deleted")
        }
    }

    fun saveFamilyMember(member: FamilyMemberEntity) {
        viewModelScope.launch {
            if (member.id == 0L) {
                repository.addFamilyMember(member)
                _messages.tryEmit("${member.name} added to family")
            } else {
                repository.updateFamilyMember(member)
                _messages.tryEmit("Family member updated")
            }
        }
    }

    fun deleteFamilyMember(member: FamilyMemberEntity) {
        viewModelScope.launch {
            repository.deleteFamilyMember(member)
            _messages.tryEmit("Family member removed")
        }
    }

    fun saveBudget(yearMonth: String, categoryId: Long, categoryName: String, limitAmount: Double) {
        viewModelScope.launch {
            if (limitAmount <= 0.0) {
                _messages.tryEmit("Budget must be greater than ₹0")
                return@launch
            }
            val existing = uiState.value.budgets.find {
                it.yearMonth == yearMonth && it.categoryId == categoryId
            }
            repository.upsertBudget(
                BudgetEntity(
                    id = existing?.id ?: 0L,
                    yearMonth = yearMonth,
                    categoryId = categoryId,
                    categoryName = categoryName,
                    limitAmount = limitAmount
                )
            )
            _messages.tryEmit("Budget saved for $categoryName")
        }
    }

    fun deleteBudget(budget: BudgetEntity) {
        viewModelScope.launch {
            repository.deleteBudget(budget)
            _messages.tryEmit("Budget removed")
        }
    }

    fun saveBill(bill: BillEntity) {
        viewModelScope.launch {
            if (bill.id == 0L) {
                repository.addBill(bill)
                _messages.tryEmit("Bill added")
            } else {
                repository.updateBill(bill)
                _messages.tryEmit("Bill updated")
            }
        }
    }

    fun deleteBill(bill: BillEntity) {
        viewModelScope.launch {
            repository.deleteBill(bill)
            _messages.tryEmit("Bill deleted")
        }
    }

    fun markBillPaid(bill: BillEntity, recordAsExpense: Boolean, paymentMethod: String = "UPI") {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            repository.updateBill(bill.copy(isPaid = true, paidDateMillis = now))
            if (recordAsExpense) {
                val matchedCat = uiState.value.categories.firstOrNull {
                    it.type == TransactionType.EXPENSE &&
                        it.name.contains(bill.billType.substringBefore(" "), ignoreCase = true)
                } ?: uiState.value.categories.firstOrNull { it.type == TransactionType.EXPENSE }
                repository.addTransaction(
                    TransactionEntity(
                        title = bill.title,
                        amount = bill.amount,
                        type = TransactionType.EXPENSE,
                        categoryId = matchedCat?.id ?: 0L,
                        categoryName = matchedCat?.name ?: bill.billType,
                        dateMillis = now,
                        paymentMethod = paymentMethod,
                        notes = "Paid from Bills & Payments"
                    )
                )
            }
            if (bill.isRecurringMonthly) {
                val nextDue = Formatters.addOneMonth(bill.dueDateMillis)
                repository.addBill(
                    bill.copy(
                        id = 0L,
                        dueDateMillis = nextDue,
                        isPaid = false,
                        paidDateMillis = null
                    )
                )
                _messages.tryEmit("Bill marked paid & next month scheduled")
            } else {
                _messages.tryEmit("Bill marked paid")
            }
        }
    }

    fun markBillUnpaid(bill: BillEntity) {
        viewModelScope.launch {
            repository.updateBill(bill.copy(isPaid = false, paidDateMillis = null))
            _messages.tryEmit("Bill marked pending")
        }
    }

    fun saveSavingsGoal(goal: SavingsGoalEntity) {
        viewModelScope.launch {
            if (goal.id == 0L) {
                repository.addSavingsGoal(goal)
                _messages.tryEmit("Savings goal created")
            } else {
                repository.updateSavingsGoal(goal)
                _messages.tryEmit("Savings goal updated")
            }
        }
    }

    fun deleteSavingsGoal(goal: SavingsGoalEntity) {
        viewModelScope.launch {
            repository.deleteSavingsGoal(goal)
            _messages.tryEmit("Savings goal deleted")
        }
    }

    fun recordSavingsEntry(
        goal: SavingsGoalEntity,
        amount: Double,
        isDeposit: Boolean,
        dateMillis: Long,
        notes: String
    ) {
        viewModelScope.launch {
            val res = repository.recordSavingsMovement(goal, amount, isDeposit, dateMillis, notes)
            res.onSuccess {
                _messages.tryEmit(if (isDeposit) "Deposit recorded" else "Withdrawal recorded")
            }.onFailure { err ->
                _messages.tryEmit(err.message ?: "Unable to record savings entry")
            }
        }
    }

    fun exportCsv(uri: Uri, transactions: List<TransactionEntity>, title: String) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                ExportManager.exportTransactionsCsv(getApplication(), uri, transactions, title)
            }
            result.onSuccess { count ->
                _messages.tryEmit("Exported $count transactions to Excel CSV")
            }.onFailure { err ->
                _messages.tryEmit("CSV export failed: ${err.message}")
            }
        }
    }

    fun exportPdf(
        uri: Uri,
        transactions: List<TransactionEntity>,
        title: String,
        periodLabel: String
    ) {
        viewModelScope.launch {
            val totalSavings = uiState.value.dashboard.totalSavings
            val result = withContext(Dispatchers.IO) {
                ExportManager.exportTransactionsPdf(
                    getApplication(),
                    uri,
                    transactions,
                    title,
                    periodLabel,
                    totalSavings
                )
            }
            result.onSuccess { count ->
                _messages.tryEmit("Exported PDF report ($count transactions)")
            }.onFailure { err ->
                _messages.tryEmit("PDF export failed: ${err.message}")
            }
        }
    }

    fun backupToJson(uri: Uri) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val json = repository.exportBackupJson()
                    val out = getApplication<Application>().contentResolver.openOutputStream(uri)
                        ?: error("Cannot open backup file")
                    out.use { it.write(json.toByteArray(Charsets.UTF_8)) }
                }
            }
            result.onSuccess {
                _messages.tryEmit("Backup saved successfully")
            }.onFailure { err ->
                _messages.tryEmit("Backup failed: ${err.message}")
            }
        }
    }

    fun restoreFromJson(uri: Uri) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val input = getApplication<Application>().contentResolver.openInputStream(uri)
                        ?: error("Cannot read backup file")
                    val json = input.use { it.bufferedReader().readText() }
                    repository.restoreBackupJson(json).getOrThrow()
                }
            }
            result.onSuccess { count ->
                _messages.tryEmit("Restored $count records successfully")
            }.onFailure { err ->
                _messages.tryEmit("Restore failed: ${err.message}")
            }
        }
    }

    fun clearAllData() {
        viewModelScope.launch {
            repository.clearAllUserData()
            _messages.tryEmit("All household records cleared")
        }
    }

    fun sendSmartSummaryNotification() {
        val state = uiState.value
        val dash = state.dashboard
        val title = "Home Money Summary (${Formatters.formatShortMonth(dash.selectedMonth)})"
        val message = "Today: ${Formatters.formatRupee(dash.todayExpenses)} • " +
            "Month Spent: ${Formatters.formatRupee(dash.thisMonthExpenses)} • " +
            "Balance: ${Formatters.formatRupee(dash.remainingBalance)} • " +
            "Pending Bills: ${dash.pendingBillsCount}"
        val posted = NotificationHelper.postAlert(getApplication(), 1001, title, message)
        if (posted) {
            _messages.tryEmit("Summary notification sent")
        } else {
            _messages.tryEmit("Enable notification permission to receive alerts")
        }
    }

    private fun maybeNotifyBudgetThreshold(tx: TransactionEntity) {
        val state = uiState.value
        if (!state.preferences.budgetAlertsEnabled) return
        val month = Formatters.yearMonthFromMillis(tx.dateMillis)
        val catBudget = state.budgets.find { it.yearMonth == month && it.categoryId == tx.categoryId }
        if (catBudget != null) {
            val spent = state.transactions
                .filter {
                    it.type == TransactionType.EXPENSE &&
                        Formatters.yearMonthFromMillis(it.dateMillis) == month &&
                        it.categoryId == tx.categoryId
                }
                .sumOf { it.amount }
            val pct = (spent / catBudget.limitAmount) * 100
            if (pct >= 100) {
                NotificationHelper.postAlert(
                    getApplication(),
                    2000 + tx.categoryId.toInt(),
                    "Budget Exceeded: ${tx.categoryName}",
                    "Spent ${Formatters.formatRupee(spent)} of ${Formatters.formatRupee(catBudget.limitAmount)} (${pct.toInt()}%)."
                )
            } else if (pct >= 80) {
                NotificationHelper.postAlert(
                    getApplication(),
                    2000 + tx.categoryId.toInt(),
                    "Budget Warning: ${tx.categoryName}",
                    "You have used ${pct.toInt()}% of your ${tx.categoryName} budget."
                )
            }
        }
    }

    private fun buildMainUiState(
        db: CombinedDbSnapshot,
        prefs: UserPreferences,
        selectedMonth: String,
        reportPeriod: ReportPeriod
    ): MainUiState {
        val catMap = db.categories.associateBy { it.id }
        val today = System.currentTimeMillis()
        val currentMonth = Formatters.currentYearMonth()

        val selectedMonthTxs = db.transactions.filter {
            Formatters.yearMonthFromMillis(it.dateMillis) == selectedMonth
        }
        val monthIncome = selectedMonthTxs.filter { it.type == TransactionType.INCOME }.sumOf { it.amount }
        val monthExpense = selectedMonthTxs.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amount }
        val balance = monthIncome - monthExpense

        val todayExpenses = db.transactions
            .filter { it.type == TransactionType.EXPENSE && Formatters.isSameDay(it.dateMillis, today) }
            .sumOf { it.amount }

        val thisMonthExpenses = db.transactions
            .filter { it.type == TransactionType.EXPENSE && Formatters.yearMonthFromMillis(it.dateMillis) == currentMonth }
            .sumOf { it.amount }

        val totalSavings = db.goals.sumOf { it.currentAmount }

        val pendingBills = db.bills.filter { !it.isPaid }.sortedBy { it.dueDateMillis }
        val pendingBillsAmount = pendingBills.sumOf { it.amount }

        val monthBudgets = db.budgets.filter { it.yearMonth == selectedMonth }
        val overallBudget = monthBudgets.find { it.categoryId == -1L }
        val overallBudgetLimit = overallBudget?.limitAmount ?: 0.0
        val budgetUsagePercent = when {
            overallBudgetLimit > 0.0 -> ((monthExpense / overallBudgetLimit) * 100.0).toFloat()
            monthIncome > 0.0 -> ((monthExpense / monthIncome) * 100.0).toFloat()
            else -> 0f
        }

        val budgetStatuses = monthBudgets.map { b ->
            val spent = if (b.categoryId == -1L) {
                monthExpense
            } else {
                selectedMonthTxs
                    .filter { it.type == TransactionType.EXPENSE && it.categoryId == b.categoryId }
                    .sumOf { it.amount }
            }
            val ratio = if (b.limitAmount > 0) (spent / b.limitAmount).toFloat() else 0f
            BudgetStatus(b, spent, b.limitAmount - spent, ratio)
        }.sortedByDescending { if (it.budget.categoryId == -1L) Float.MAX_VALUE else it.ratio }

        // Build Smart Alerts
        val alerts = mutableListOf<SmartAlert>()
        if (prefs.budgetAlertsEnabled) {
            budgetStatuses.forEach { bs ->
                val pct = (bs.ratio * 100).toInt()
                if (bs.ratio >= 1f) {
                    alerts.add(
                        SmartAlert(
                            id = "budget_crit_${bs.budget.id}",
                            title = "${bs.budget.categoryName} exceeded ($pct%)",
                            message = "Spent ${Formatters.formatRupee(bs.spent)} vs budget ${Formatters.formatRupee(bs.budget.limitAmount)}",
                            severity = AlertSeverity.CRITICAL,
                            categoryLabel = "Budget Alert"
                        )
                    )
                } else if (bs.ratio >= 0.8f) {
                    alerts.add(
                        SmartAlert(
                            id = "budget_warn_${bs.budget.id}",
                            title = "${bs.budget.categoryName} reached $pct%",
                            message = "${Formatters.formatRupee(bs.remaining)} remaining for ${Formatters.formatMonthYearLabel(selectedMonth)}",
                            severity = AlertSeverity.WARNING,
                            categoryLabel = "Budget Alert"
                        )
                    )
                }
            }
        }
        if (monthExpense > monthIncome && monthIncome > 0.0) {
            alerts.add(
                SmartAlert(
                    id = "overspend_$selectedMonth",
                    title = "Overspending detected",
                    message = "Expenses exceed income by ${Formatters.formatRupee(monthExpense - monthIncome)} this month.",
                    severity = AlertSeverity.CRITICAL,
                    categoryLabel = "Overspending"
                )
            )
        }
        if (prefs.billRemindersEnabled) {
            pendingBills.filter { it.reminderEnabled }.forEach { bill ->
                val days = Formatters.daysUntil(bill.dueDateMillis)
                if (days < 0) {
                    alerts.add(
                        SmartAlert(
                            id = "bill_overdue_${bill.id}",
                            title = "${bill.title} is overdue",
                            message = "${Formatters.formatRupee(bill.amount)} was due on ${Formatters.formatDate(bill.dueDateMillis)}",
                            severity = AlertSeverity.CRITICAL,
                            categoryLabel = "Bill Reminder"
                        )
                    )
                } else if (days <= 5) {
                    val whenText = when (days) {
                        0 -> "due today"
                        1 -> "due tomorrow"
                        else -> "due in $days days"
                    }
                    alerts.add(
                        SmartAlert(
                            id = "bill_due_${bill.id}",
                            title = "${bill.title} $whenText",
                            message = "${Formatters.formatRupee(bill.amount)} • ${Formatters.formatDate(bill.dueDateMillis)}",
                            severity = AlertSeverity.WARNING,
                            categoryLabel = "Bill Reminder"
                        )
                    )
                }
            }
        }
        if (prefs.dailySummaryEnabled) {
            alerts.add(
                SmartAlert(
                    id = "daily_summary",
                    title = "Today's Expense Summary",
                    message = if (todayExpenses > 0) {
                        "Total spent today: ${Formatters.formatRupee(todayExpenses)}"
                    } else {
                        "No expenses logged today yet."
                    },
                    severity = AlertSeverity.INFO,
                    categoryLabel = "Daily Summary"
                )
            )
        }
        alerts.add(
            SmartAlert(
                id = "monthly_summary_$selectedMonth",
                title = "Monthly Summary • ${Formatters.formatShortMonth(selectedMonth)}",
                message = "Income ${Formatters.formatRupee(monthIncome)} • Expense ${Formatters.formatRupee(monthExpense)} • Saved ${Formatters.formatRupee(totalSavings)}",
                severity = AlertSeverity.INFO,
                categoryLabel = "Monthly Summary"
            )
        )

        val topMonthCategories = buildCategorySpends(
            selectedMonthTxs.filter { it.type == TransactionType.EXPENSE },
            catMap
        )

        val dashboard = DashboardSummary(
            selectedMonth = selectedMonth,
            totalMonthlyIncome = monthIncome,
            totalMonthlyExpenses = monthExpense,
            remainingBalance = balance,
            totalSavings = totalSavings,
            todayExpenses = todayExpenses,
            thisMonthExpenses = thisMonthExpenses,
            pendingBillsCount = pendingBills.size,
            pendingBillsAmount = pendingBillsAmount,
            overallBudgetLimit = overallBudgetLimit,
            budgetUsagePercent = budgetUsagePercent,
            recentTransactions = db.transactions.take(6),
            topCategories = topMonthCategories,
            upcomingBills = pendingBills.take(4),
            alerts = alerts
        )

        val memberSpends = db.members.map { m ->
            val mTxs = selectedMonthTxs.filter { it.memberId == m.id }
            MemberSpend(
                member = m,
                totalExpense = mTxs.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amount },
                totalIncome = mTxs.filter { it.type == TransactionType.INCOME }.sumOf { it.amount },
                transactionCount = mTxs.size
            )
        }

        val report = buildReportData(db.transactions, catMap, selectedMonth, reportPeriod)

        return MainUiState(
            selectedMonth = selectedMonth,
            reportPeriod = reportPeriod,
            categories = db.categories,
            familyMembers = db.members,
            transactions = db.transactions,
            budgets = db.budgets,
            bills = db.bills,
            savingsGoals = db.goals,
            savingsEntries = db.savingsEntries,
            preferences = prefs,
            dashboard = dashboard,
            budgetStatuses = budgetStatuses,
            memberSpends = memberSpends,
            report = report,
            smartAlerts = alerts
        )
    }

    private fun buildCategorySpends(
        expenses: List<TransactionEntity>,
        catMap: Map<Long, CategoryEntity>
    ): List<CategorySpend> {
        val total = expenses.sumOf { it.amount }
        if (total <= 0.0) return emptyList()
        return expenses
            .groupBy { it.categoryId to it.categoryName }
            .map { (key, list) ->
                val sum = list.sumOf { it.amount }
                val cat = catMap[key.first]
                CategorySpend(
                    categoryId = key.first,
                    categoryName = key.second,
                    amount = sum,
                    colorHex = cat?.colorHex ?: 0xFF0B6E4FL,
                    iconKey = cat?.iconKey ?: "category",
                    percentage = ((sum / total) * 100.0).toFloat()
                )
            }
            .sortedByDescending { it.amount }
    }

    private fun buildReportData(
        allTxs: List<TransactionEntity>,
        catMap: Map<Long, CategoryEntity>,
        selectedMonth: String,
        period: ReportPeriod
    ): ReportData {
        val today = System.currentTimeMillis()
        val year = selectedMonth.substringBefore("-").toIntOrNull() ?: Calendar.getInstance().get(Calendar.YEAR)

        val (range, label) = when (period) {
            ReportPeriod.DAILY -> (Formatters.startOfDay(today) to Formatters.endOfDay(today)) to Formatters.formatDate(today)
            ReportPeriod.WEEKLY -> {
                val r = Formatters.weekRange(today)
                r to "${Formatters.formatDayMonth(r.first)} – ${Formatters.formatDayMonth(r.second)}"
            }
            ReportPeriod.MONTHLY -> Formatters.monthRange(selectedMonth) to Formatters.formatMonthYearLabel(selectedMonth)
            ReportPeriod.YEARLY -> Formatters.yearRange(year) to year.toString()
        }

        val filtered = allTxs.filter { it.dateMillis in range.first..range.second }
        val totalInc = filtered.filter { it.type == TransactionType.INCOME }.sumOf { it.amount }
        val totalExp = filtered.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amount }

        val comparisonPoints = when (period) {
            ReportPeriod.DAILY -> listOf(
                ComparisonBarPoint("Today", totalInc, totalExp)
            )
            ReportPeriod.WEEKLY -> {
                val dayLabels = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
                (0..6).map { offset ->
                    val start = range.first + offset * 86_400_000L
                    val end = start + 86_400_000L - 1
                    val dayTxs = filtered.filter { it.dateMillis in start..end }
                    ComparisonBarPoint(
                        dayLabels[offset],
                        dayTxs.filter { it.type == TransactionType.INCOME }.sumOf { it.amount },
                        dayTxs.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amount }
                    )
                }
            }
            ReportPeriod.MONTHLY -> {
                // Compare last 6 months ending at selectedMonth
                (-5..0).map { delta ->
                    val ym = Formatters.shiftYearMonth(selectedMonth, delta)
                    val mTxs = allTxs.filter { Formatters.yearMonthFromMillis(it.dateMillis) == ym }
                    ComparisonBarPoint(
                        Formatters.formatShortMonth(ym),
                        mTxs.filter { it.type == TransactionType.INCOME }.sumOf { it.amount },
                        mTxs.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amount }
                    )
                }
            }
            ReportPeriod.YEARLY -> {
                (1..12).map { m ->
                    val ym = Formatters.yearMonthOf(year, m)
                    val mTxs = allTxs.filter { Formatters.yearMonthFromMillis(it.dateMillis) == ym }
                    ComparisonBarPoint(
                        Formatters.formatShortMonth(ym),
                        mTxs.filter { it.type == TransactionType.INCOME }.sumOf { it.amount },
                        mTxs.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amount }
                    )
                }
            }
        }

        return ReportData(
            period = period,
            periodLabel = label,
            totalIncome = totalInc,
            totalExpense = totalExp,
            netSavings = totalInc - totalExp,
            categorySpends = buildCategorySpends(
                filtered.filter { it.type == TransactionType.EXPENSE },
                catMap
            ),
            comparisonPoints = comparisonPoints,
            filteredTransactions = filtered
        )
    }

    class Factory(private val app: HomeMoneyApp) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return FinanceViewModel(
                application = app,
                repository = app.container.repository,
                preferencesManager = app.container.preferences
            ) as T
        }
    }
}
