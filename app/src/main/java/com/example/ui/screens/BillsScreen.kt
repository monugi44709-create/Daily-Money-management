package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.BillEntity
import com.example.data.local.BillType
import com.example.data.local.PaymentMethod
import com.example.ui.components.CleanCard
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.EmptyStateIllustrated
import com.example.ui.components.SubScreenTopBar
import com.example.ui.model.MainUiState
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.WarningAmber
import com.example.util.Formatters

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BillsScreen(
    state: MainUiState,
    onSaveBill: (BillEntity) -> Unit,
    onDeleteBill: (BillEntity) -> Unit,
    onMarkPaid: (BillEntity, Boolean, String) -> Unit,
    onMarkUnpaid: (BillEntity) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    var showForm by remember { mutableStateOf(false) }
    var editingBill by remember { mutableStateOf<BillEntity?>(null) }
    var payCandidate by remember { mutableStateOf<BillEntity?>(null) }
    var deleteCandidate by remember { mutableStateOf<BillEntity?>(null) }
    var filterTab by remember { mutableStateOf("PENDING") } // PENDING, PAID, ALL

    val pendingBills = remember(state.bills) { state.bills.filter { !it.isPaid } }
    val paidBills = remember(state.bills) { state.bills.filter { it.isPaid } }
    val shownBills = when (filterTab) {
        "PENDING" -> pendingBills
        "PAID" -> paidBills
        else -> state.bills
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            SubScreenTopBar(title = "Bills & Payments", onBack = onBack)
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editingBill = null
                    showForm = true
                },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("add_bill_fab")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Add bill")
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Summary Strip
                item {
                    CleanCard(containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text("Pending Bills", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    Formatters.formatRupee(pendingBills.sumOf { it.amount }),
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = WarningAmber
                                )
                                Text("${pendingBills.size} upcoming", style = MaterialTheme.typography.labelSmall)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("Paid", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    Formatters.formatRupee(paidBills.sumOf { it.amount }),
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = IncomeGreen
                                )
                                Text("${paidBills.size} completed", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }

                // Filter Tabs
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = filterTab == "PENDING",
                            onClick = { filterTab = "PENDING" },
                            label = { Text("Pending (${pendingBills.size})") }
                        )
                        FilterChip(
                            selected = filterTab == "PAID",
                            onClick = { filterTab = "PAID" },
                            label = { Text("Paid (${paidBills.size})") }
                        )
                        FilterChip(
                            selected = filterTab == "ALL",
                            onClick = { filterTab = "ALL" },
                            label = { Text("All (${state.bills.size})") }
                        )
                    }
                }

                if (shownBills.isEmpty()) {
                    item {
                        CleanCard {
                            EmptyStateIllustrated(
                                title = if (filterTab == "PAID") "No paid bills yet" else "No pending bills",
                                subtitle = "Track electricity, water, gas, internet, rent, school fees, and EMIs with due-date reminders.",
                                actionLabel = "Add Bill",
                                onAction = {
                                    editingBill = null
                                    showForm = true
                                },
                                showIllustration = false,
                                icon = Icons.Rounded.ReceiptLong
                            )
                        }
                    }
                } else {
                    items(shownBills, key = { it.id }) { bill ->
                        val days = Formatters.daysUntil(bill.dueDateMillis)
                        val statusColor = when {
                            bill.isPaid -> IncomeGreen
                            days < 0 -> ExpenseRed
                            days <= 3 -> WarningAmber
                            else -> MaterialTheme.colorScheme.primary
                        }
                        val statusLabel = when {
                            bill.isPaid -> "Paid ${bill.paidDateMillis?.let { Formatters.formatDate(it) } ?: ""}"
                            days < 0 -> "Overdue by ${-days} days"
                            days == 0 -> "Due today"
                            days == 1 -> "Due tomorrow"
                            else -> "Due in $days days"
                        }
                        CleanCard {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(statusColor.copy(alpha = 0.14f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = if (bill.isPaid) Icons.Rounded.CheckCircle else Icons.Rounded.ReceiptLong,
                                            contentDescription = bill.billType,
                                            tint = statusColor,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = bill.title,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "${bill.billType} • ${Formatters.formatDate(bill.dueDateMillis)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = statusLabel,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = statusColor,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            if (bill.isRecurringMonthly) {
                                                Spacer(Modifier.width(6.dp))
                                                Text(
                                                    text = "• Monthly",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            if (bill.reminderEnabled && !bill.isPaid) {
                                                Spacer(Modifier.width(6.dp))
                                                Icon(
                                                    Icons.Rounded.NotificationsActive,
                                                    contentDescription = "Reminder on",
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(13.dp)
                                                )
                                            }
                                        }
                                    }
                                    Text(
                                        text = Formatters.formatRupee(bill.amount),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Spacer(Modifier.height(10.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    IconButton(onClick = {
                                        editingBill = bill
                                        showForm = true
                                    }) {
                                        Icon(Icons.Rounded.Edit, contentDescription = stringResource(R.string.cd_edit), modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(onClick = { deleteCandidate = bill }) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = stringResource(R.string.cd_delete), tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                                    }
                                    Spacer(Modifier.width(4.dp))
                                    if (!bill.isPaid) {
                                        Button(
                                            onClick = { payCandidate = bill },
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier.testTag("mark_bill_paid_${bill.id}")
                                        ) {
                                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Mark Paid")
                                        }
                                    } else {
                                        OutlinedButton(
                                            onClick = { onMarkUnpaid(bill) },
                                            shape = RoundedCornerShape(12.dp)
                                        ) {
                                            Icon(Icons.Rounded.Replay, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Undo Paid")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                item { Spacer(Modifier.height(72.dp)) }
            }
        }
    }

    if (showForm) {
        var title by remember(editingBill) { mutableStateOf(editingBill?.title ?: "") }
        var billType by remember(editingBill) { mutableStateOf(editingBill?.billType ?: BillType.ALL.first()) }
        var amountText by remember(editingBill) {
            mutableStateOf(editingBill?.let { if (it.amount % 1.0 == 0.0) it.amount.toLong().toString() else it.amount.toString() } ?: "")
        }
        var dueDateMillis by remember(editingBill) {
            mutableLongStateOf(editingBill?.dueDateMillis ?: System.currentTimeMillis() + 5 * 86_400_000L)
        }
        var recurring by remember(editingBill) { mutableStateOf(editingBill?.isRecurringMonthly ?: true) }
        var reminder by remember(editingBill) { mutableStateOf(editingBill?.reminderEnabled ?: true) }
        var notes by remember(editingBill) { mutableStateOf(editingBill?.notes ?: "") }
        var error by remember { mutableStateOf<String?>(null) }
        var showDatePicker by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { showForm = false },
            title = { Text(if (editingBill == null) "Add Bill" else "Edit Bill") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        BillType.ALL.forEach { t ->
                            FilterChip(
                                selected = billType == t,
                                onClick = {
                                    billType = t
                                    if (title.isBlank()) title = t
                                },
                                label = { Text(t) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it; error = null },
                        label = { Text("Bill Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("bill_title_input")
                    )
                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { amountText = it.filter { c -> c.isDigit() || c == '.' }; error = null },
                        label = { Text("Amount (₹)") },
                        prefix = { Text("₹ ") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth().testTag("bill_amount_input")
                    )
                    OutlinedButton(
                        onClick = { showDatePicker = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.CalendarToday, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Due: ${Formatters.formatDate(dueDateMillis)}")
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Recurring monthly", style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = recurring, onCheckedChange = { recurring = it })
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Enable reminder alert", style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = reminder, onCheckedChange = { reminder = it })
                    }
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("Notes / Consumer No.") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (error != null) {
                        Text(error!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val amt = Formatters.parsePositiveAmount(amountText)
                        if (amt == null) {
                            error = "Enter a valid positive bill amount"
                        } else {
                            onSaveBill(
                                BillEntity(
                                    id = editingBill?.id ?: 0L,
                                    title = title.trim().ifEmpty { billType },
                                    billType = billType,
                                    amount = amt,
                                    dueDateMillis = dueDateMillis,
                                    isPaid = editingBill?.isPaid ?: false,
                                    paidDateMillis = editingBill?.paidDateMillis,
                                    isRecurringMonthly = recurring,
                                    reminderEnabled = reminder,
                                    notes = notes.trim()
                                )
                            )
                            showForm = false
                        }
                    },
                    modifier = Modifier.testTag("save_bill_button")
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showForm = false }) { Text("Cancel") }
            }
        )

        if (showDatePicker) {
            val dpState = rememberDatePickerState(initialSelectedDateMillis = dueDateMillis)
            DatePickerDialog(
                onDismissRequest = { showDatePicker = false },
                confirmButton = {
                    TextButton(onClick = {
                        dpState.selectedDateMillis?.let { dueDateMillis = it }
                        showDatePicker = false
                    }) { Text("OK") }
                },
                dismissButton = { TextButton(onClick = { showDatePicker = false }) { Text("Cancel") } }
            ) { DatePicker(state = dpState) }
        }
    }

    payCandidate?.let { bill ->
        var logExpense by remember { mutableStateOf(true) }
        var paymentMode by remember { mutableStateOf("UPI") }
        AlertDialog(
            onDismissRequest = { payCandidate = null },
            title = { Text("Mark \"${bill.title}\" Paid?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Amount: ${Formatters.formatRupee(bill.amount)}", fontWeight = FontWeight.Bold)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = logExpense, onCheckedChange = { logExpense = it })
                        Text("Also record this in Expense History", style = MaterialTheme.typography.bodyMedium)
                    }
                    if (logExpense) {
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            PaymentMethod.ALL.forEach { mode ->
                                FilterChip(
                                    selected = paymentMode == mode,
                                    onClick = { paymentMode = mode },
                                    label = { Text(mode) }
                                )
                            }
                        }
                    }
                    if (bill.isRecurringMonthly) {
                        Text(
                            "Since this bill is monthly, next month's due date will be scheduled automatically.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    onMarkPaid(bill, logExpense, paymentMode)
                    payCandidate = null
                }) { Text("Confirm Paid") }
            },
            dismissButton = {
                TextButton(onClick = { payCandidate = null }) { Text("Cancel") }
            }
        )
    }

    deleteCandidate?.let { bill ->
        ConfirmDeleteDialog(
            title = "Delete Bill?",
            message = "Remove \"${bill.title}\" (${Formatters.formatRupee(bill.amount)})?",
            onConfirm = {
                onDeleteBill(bill)
                deleteCandidate = null
            },
            onDismiss = { deleteCandidate = null }
        )
    }
}
