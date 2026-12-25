package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.PaymentMethod
import com.example.data.local.TransactionEntity
import com.example.data.local.TransactionType
import com.example.ui.components.CleanCard
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.EmptyStateIllustrated
import com.example.ui.components.MonthSelector
import com.example.ui.components.TransactionRow
import com.example.ui.model.MainUiState
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.IncomeGreen
import com.example.util.Formatters

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionsScreen(
    state: MainUiState,
    onShiftMonth: (Int) -> Unit,
    onAddClick: (String) -> Unit,
    onEditTransaction: (TransactionEntity) -> Unit,
    onDeleteTransaction: (TransactionEntity) -> Unit,
    onExportPdf: (List<TransactionEntity>, String, String) -> Unit,
    onExportCsv: (List<TransactionEntity>, String) -> Unit,
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }
    var typeFilter by remember { mutableStateOf("ALL") } // ALL, EXPENSE, INCOME
    var selectedCategoryId by remember { mutableStateOf<Long?>(null) }
    var selectedPayment by remember { mutableStateOf<String?>(null) }
    var selectedMemberId by remember { mutableStateOf<Long?>(null) }
    var fromDateMillis by remember { mutableStateOf<Long?>(null) }
    var toDateMillis by remember { mutableStateOf<Long?>(null) }
    var pickingFromDate by remember { mutableStateOf(false) }
    var pickingToDate by remember { mutableStateOf(false) }
    var showAllMonths by remember { mutableStateOf(false) }
    var showFilters by remember { mutableStateOf(false) }
    var showExportMenu by remember { mutableStateOf(false) }
    var deleteCandidate by remember { mutableStateOf<TransactionEntity?>(null) }

    val catMap = remember(state.categories) { state.categories.associateBy { it.id } }

    val filtered = remember(
        state.transactions,
        state.selectedMonth,
        showAllMonths,
        fromDateMillis,
        toDateMillis,
        searchQuery,
        typeFilter,
        selectedCategoryId,
        selectedPayment,
        selectedMemberId
    ) {
        val q = searchQuery.trim().lowercase()
        val hasCustomRange = fromDateMillis != null || toDateMillis != null
        state.transactions.filter { tx ->
            val dateOk = when {
                hasCustomRange -> {
                    val afterFrom = fromDateMillis?.let { tx.dateMillis >= Formatters.startOfDay(it) } ?: true
                    val beforeTo = toDateMillis?.let { tx.dateMillis <= Formatters.endOfDay(it) } ?: true
                    afterFrom && beforeTo
                }
                showAllMonths -> true
                else -> Formatters.yearMonthFromMillis(tx.dateMillis) == state.selectedMonth
            }
            val typeOk = typeFilter == "ALL" || tx.type == typeFilter
            val catOk = selectedCategoryId == null || tx.categoryId == selectedCategoryId
            val payOk = selectedPayment == null || tx.paymentMethod == selectedPayment
            val memberOk = selectedMemberId == null || tx.memberId == selectedMemberId
            val searchOk = q.isEmpty() ||
                tx.title.lowercase().contains(q) ||
                tx.categoryName.lowercase().contains(q) ||
                tx.notes.lowercase().contains(q) ||
                (tx.memberName?.lowercase()?.contains(q) == true) ||
                tx.paymentMethod.lowercase().contains(q)
            dateOk && typeOk && catOk && payOk && memberOk && searchOk
        }
    }

    val totalIncome = remember(filtered) {
        filtered.filter { it.type == TransactionType.INCOME }.sumOf { it.amount }
    }
    val totalExpense = remember(filtered) {
        filtered.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amount }
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Transaction History",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Row {
                        IconButton(
                            onClick = { showFilters = !showFilters },
                            modifier = Modifier.testTag("tx_filter_toggle")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.FilterList,
                                contentDescription = "Filter transactions",
                                tint = if (showFilters || selectedCategoryId != null || selectedPayment != null || selectedMemberId != null) {
                                    MaterialTheme.colorScheme.primary
                                } else MaterialTheme.colorScheme.onBackground
                            )
                        }
                        Box {
                            IconButton(
                                onClick = { showExportMenu = true },
                                modifier = Modifier.testTag("tx_export_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Download,
                                    contentDescription = "Export transactions",
                                    tint = MaterialTheme.colorScheme.onBackground
                                )
                            }
                            DropdownMenu(
                                expanded = showExportMenu,
                                onDismissRequest = { showExportMenu = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Export as PDF Report") },
                                    leadingIcon = { Icon(Icons.Rounded.PictureAsPdf, contentDescription = null) },
                                    onClick = {
                                        showExportMenu = false
                                        val label = if (showAllMonths) "All Months" else Formatters.formatMonthYearLabel(state.selectedMonth)
                                        onExportPdf(filtered, "Transaction Statement", label)
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Export as Excel (CSV)") },
                                    leadingIcon = { Icon(Icons.Rounded.TableChart, contentDescription = null) },
                                    onClick = {
                                        showExportMenu = false
                                        val label = if (showAllMonths) "All Months" else Formatters.formatMonthYearLabel(state.selectedMonth)
                                        onExportCsv(filtered, "Home Money Manager - $label")
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // Month Selector + All Months toggle
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    if (!showAllMonths) {
                        MonthSelector(
                            yearMonth = state.selectedMonth,
                            onPrevious = { onShiftMonth(-1) },
                            onNext = { onShiftMonth(1) }
                        )
                    } else {
                        Text(
                            text = "Showing all dates",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    FilterChip(
                        selected = showAllMonths,
                        onClick = { showAllMonths = !showAllMonths },
                        label = { Text("All Time") },
                        modifier = Modifier.testTag("filter_all_time")
                    )
                }
            }

            // Search Bar
            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search title, category, member, notes...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.cd_clear_search))
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("tx_search_input")
                )
            }

            // Type Filter Chips
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = typeFilter == "ALL",
                        onClick = { typeFilter = "ALL" },
                        label = { Text("All (${filtered.size})") }
                    )
                    FilterChip(
                        selected = typeFilter == TransactionType.EXPENSE,
                        onClick = { typeFilter = TransactionType.EXPENSE },
                        label = { Text("Expenses") }
                    )
                    FilterChip(
                        selected = typeFilter == TransactionType.INCOME,
                        onClick = { typeFilter = TransactionType.INCOME },
                        label = { Text("Income") }
                    )
                }
            }

            // Expandable Extra Filters
            item {
                AnimatedVisibility(visible = showFilters) {
                    CleanCard {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text("Payment Mode", style = MaterialTheme.typography.labelLarge)
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FilterChip(
                                    selected = selectedPayment == null,
                                    onClick = { selectedPayment = null },
                                    label = { Text("Any") }
                                )
                                PaymentMethod.ALL.forEach { mode ->
                                    FilterChip(
                                        selected = selectedPayment == mode,
                                        onClick = { selectedPayment = if (selectedPayment == mode) null else mode },
                                        label = { Text(mode) }
                                    )
                                }
                            }

                            Text("Category", style = MaterialTheme.typography.labelLarge)
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FilterChip(
                                    selected = selectedCategoryId == null,
                                    onClick = { selectedCategoryId = null },
                                    label = { Text("All Categories") }
                                )
                                state.categories.forEach { cat ->
                                    FilterChip(
                                        selected = selectedCategoryId == cat.id,
                                        onClick = { selectedCategoryId = if (selectedCategoryId == cat.id) null else cat.id },
                                        label = { Text(cat.name) }
                                    )
                                }
                            }

                            if (state.familyMembers.isNotEmpty()) {
                                Text("Family Member", style = MaterialTheme.typography.labelLarge)
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    FilterChip(
                                        selected = selectedMemberId == null,
                                        onClick = { selectedMemberId = null },
                                        label = { Text("Everyone") }
                                    )
                                    state.familyMembers.forEach { m ->
                                        FilterChip(
                                            selected = selectedMemberId == m.id,
                                            onClick = { selectedMemberId = if (selectedMemberId == m.id) null else m.id },
                                            label = { Text(m.name) }
                                        )
                                    }
                                }
                            }

                            Text("Date Range", style = MaterialTheme.typography.labelLarge)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { pickingFromDate = true },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Rounded.CalendarToday, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(fromDateMillis?.let { Formatters.formatDate(it) } ?: "From Date")
                                }
                                OutlinedButton(
                                    onClick = { pickingToDate = true },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Rounded.CalendarToday, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(toDateMillis?.let { Formatters.formatDate(it) } ?: "To Date")
                                }
                            }

                            OutlinedButton(
                                onClick = {
                                    selectedCategoryId = null
                                    selectedPayment = null
                                    selectedMemberId = null
                                    fromDateMillis = null
                                    toDateMillis = null
                                    typeFilter = "ALL"
                                    searchQuery = ""
                                },
                                modifier = Modifier.align(Alignment.End)
                            ) {
                                Text("Reset Filters")
                            }
                        }
                    }
                }
            }

            // Totals Summary Strip
            item {
                CleanCard {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(horizontalAlignment = Alignment.Start) {
                            Text("Income", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                Formatters.formatRupee(totalIncome),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = IncomeGreen
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Expenses", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                Formatters.formatRupee(totalExpense),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = ExpenseRed
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("Net Balance", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                Formatters.formatRupee(totalIncome - totalExpense),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            if (filtered.isEmpty()) {
                item {
                    CleanCard {
                        EmptyStateIllustrated(
                            title = if (state.transactions.isEmpty()) "No transactions yet" else "No matching records",
                            subtitle = if (state.transactions.isEmpty()) {
                                "Tap Add to log your household income or expenses."
                            } else {
                                "Try changing your search, month, or category filters."
                            },
                            actionLabel = if (state.transactions.isEmpty()) "Add Expense" else null,
                            onAction = if (state.transactions.isEmpty()) ({ onAddClick(TransactionType.EXPENSE) }) else null,
                            showIllustration = state.transactions.isEmpty()
                        )
                    }
                }
            } else {
                items(filtered, key = { it.id }) { tx ->
                    TransactionRow(
                        tx = tx,
                        category = catMap[tx.categoryId],
                        onClick = { onEditTransaction(tx) },
                        onEdit = { onEditTransaction(tx) },
                        onDelete = { deleteCandidate = tx }
                    )
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }

    if (pickingFromDate) {
        val dpState = rememberDatePickerState(initialSelectedDateMillis = fromDateMillis ?: System.currentTimeMillis())
        DatePickerDialog(
            onDismissRequest = { pickingFromDate = false },
            confirmButton = {
                TextButton(onClick = {
                    fromDateMillis = dpState.selectedDateMillis
                    pickingFromDate = false
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { pickingFromDate = false }) { Text("Cancel") } }
        ) { DatePicker(state = dpState) }
    }

    if (pickingToDate) {
        val dpState = rememberDatePickerState(initialSelectedDateMillis = toDateMillis ?: System.currentTimeMillis())
        DatePickerDialog(
            onDismissRequest = { pickingToDate = false },
            confirmButton = {
                TextButton(onClick = {
                    toDateMillis = dpState.selectedDateMillis
                    pickingToDate = false
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { pickingToDate = false }) { Text("Cancel") } }
        ) { DatePicker(state = dpState) }
    }

    deleteCandidate?.let { tx ->
        ConfirmDeleteDialog(
            title = "Delete Transaction?",
            message = "Remove \"${tx.title}\" (${Formatters.formatRupee(tx.amount)}) permanently from your history?",
            onConfirm = {
                onDeleteTransaction(tx)
                deleteCandidate = null
            },
            onDismiss = { deleteCandidate = null }
        )
    }
}
