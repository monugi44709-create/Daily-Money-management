package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.CategoryEntity
import com.example.data.local.FamilyMemberEntity
import com.example.data.local.PaymentMethod
import com.example.data.local.TransactionEntity
import com.example.data.local.TransactionType
import com.example.ui.components.CleanCard
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.IncomeGreen
import com.example.util.CategoryIcons
import com.example.util.Formatters

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddTransactionScreen(
    initialType: String,
    editingTransaction: TransactionEntity?,
    categories: List<CategoryEntity>,
    familyMembers: List<FamilyMemberEntity>,
    onSave: (TransactionEntity) -> Unit,
    onCancel: () -> Unit,
    onOpenCategories: () -> Unit,
    onOpenFamily: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onCancel)

    var type by remember(editingTransaction, initialType) {
        mutableStateOf(editingTransaction?.type ?: initialType)
    }
    var title by remember(editingTransaction) {
        mutableStateOf(editingTransaction?.title ?: "")
    }
    var amountText by remember(editingTransaction) {
        mutableStateOf(
            editingTransaction?.let {
                if (it.amount % 1.0 == 0.0) it.amount.toLong().toString() else it.amount.toString()
            } ?: ""
        )
    }
    val typeCategories = remember(categories, type) {
        categories.filter { it.type == type }
    }
    var selectedCategoryId by remember(editingTransaction, typeCategories) {
        val existing = editingTransaction?.takeIf { it.type == type }?.categoryId
        mutableLongStateOf(
            if (existing != null && typeCategories.any { it.id == existing }) existing
            else typeCategories.firstOrNull()?.id ?: 0L
        )
    }
    var dateMillis by remember(editingTransaction) {
        mutableLongStateOf(editingTransaction?.dateMillis ?: System.currentTimeMillis())
    }
    var paymentMethod by remember(editingTransaction) {
        mutableStateOf(editingTransaction?.paymentMethod ?: PaymentMethod.ALL.first())
    }
    var selectedMemberId by remember(editingTransaction) {
        mutableStateOf(editingTransaction?.memberId)
    }
    var notes by remember(editingTransaction) {
        mutableStateOf(editingTransaction?.notes ?: "")
    }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var showDatePicker by remember { mutableStateOf(false) }

    val isExpense = type == TransactionType.EXPENSE
    val accent = if (isExpense) ExpenseRed else IncomeGreen

    Column(modifier = modifier.fillMaxSize()) {
        TopAppBar(
            title = {
                Text(
                    text = when {
                        editingTransaction != null && isExpense -> "Edit Expense"
                        editingTransaction != null -> "Edit Income"
                        isExpense -> "Add Expense"
                        else -> "Add Income"
                    },
                    style = MaterialTheme.typography.headlineSmall
                )
            },
            navigationIcon = {
                IconButton(onClick = onCancel, modifier = Modifier.testTag("entry_close_button")) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close")
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.background
            )
        )

        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 640.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Expense / Income Toggle
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(4.dp)
                        ) {
                            TypeToggleSegment(
                                label = "Expense",
                                selected = isExpense,
                                activeColor = ExpenseRed,
                                onClick = {
                                    type = TransactionType.EXPENSE
                                    errorMessage = null
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("toggle_expense")
                            )
                            TypeToggleSegment(
                                label = "Income",
                                selected = !isExpense,
                                activeColor = IncomeGreen,
                                onClick = {
                                    type = TransactionType.INCOME
                                    errorMessage = null
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("toggle_income")
                            )
                        }
                    }
                }

                // Amount Input Card
                item {
                    CleanCard {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = if (isExpense) "Expense Amount (₹)" else "Income Amount (₹)",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(8.dp))
                            OutlinedTextField(
                                value = amountText,
                                onValueChange = { input ->
                                    val filtered = input.filter { it.isDigit() || it == '.' }
                                    if (filtered.count { it == '.' } <= 1) {
                                        amountText = filtered
                                        errorMessage = null
                                    }
                                },
                                prefix = {
                                    Text(
                                        text = "₹ ",
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = accent,
                                        fontWeight = FontWeight.Bold
                                    )
                                },
                                placeholder = { Text("0") },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.headlineMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                ),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("amount_input")
                            )
                        }
                    }
                }

                // Title & Date
                item {
                    CleanCard {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            OutlinedTextField(
                                value = title,
                                onValueChange = {
                                    title = it
                                    errorMessage = null
                                },
                                label = {
                                    Text(if (isExpense) "Expense Name" else "Income Source Title")
                                },
                                placeholder = {
                                    Text(
                                        if (isExpense) "e.g., Monthly groceries, Milk, Electricity"
                                        else "e.g., April salary, Freelance project"
                                    )
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("title_input")
                            )

                            OutlinedButton(
                                onClick = { showDatePicker = true },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("date_picker_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CalendarToday,
                                    contentDescription = "Select date",
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = "Date: ${Formatters.formatDate(dateMillis)}",
                                    style = MaterialTheme.typography.titleSmall,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "Change",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }

                // Category Selector
                item {
                    CleanCard {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Category",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                TextButton(onClick = onOpenCategories) {
                                    Icon(
                                        Icons.Rounded.Add,
                                        contentDescription = "Add custom category",
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text("Custom")
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                typeCategories.forEach { cat ->
                                    val selected = cat.id == selectedCategoryId
                                    val catColor = Color(cat.colorHex)
                                    FilterChip(
                                        selected = selected,
                                        onClick = { selectedCategoryId = cat.id },
                                        label = {
                                            Text(
                                                text = cat.name,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = if (selected) Icons.Rounded.Check
                                                else CategoryIcons.resolve(cat.iconKey),
                                                contentDescription = null,
                                                tint = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else catColor,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                        ),
                                        modifier = Modifier.testTag("cat_chip_${cat.name}")
                                    )
                                }
                            }
                        }
                    }
                }

                // Payment Method
                item {
                    CleanCard {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = "Payment Method",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(Modifier.height(10.dp))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                PaymentMethod.ALL.forEach { method ->
                                    FilterChip(
                                        selected = paymentMethod == method,
                                        onClick = { paymentMethod = method },
                                        label = { Text(method) },
                                        modifier = Modifier.testTag("payment_chip_$method")
                                    )
                                }
                            }
                        }
                    }
                }

                // Family Member
                item {
                    CleanCard {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Family Member (Optional)",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                TextButton(onClick = onOpenFamily) {
                                    Icon(Icons.Rounded.Group, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Manage")
                                }
                            }
                            if (familyMembers.isEmpty()) {
                                Text(
                                    text = "No family members added yet. Tap Manage to add Father, Mother, etc.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                Spacer(Modifier.height(8.dp))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    FilterChip(
                                        selected = selectedMemberId == null,
                                        onClick = { selectedMemberId = null },
                                        label = { Text("Household") }
                                    )
                                    familyMembers.forEach { m ->
                                        FilterChip(
                                            selected = selectedMemberId == m.id,
                                            onClick = { selectedMemberId = m.id },
                                            label = { Text("${m.name} (${m.relation})") }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Notes
                item {
                    CleanCard {
                        Column(modifier = Modifier.padding(16.dp)) {
                            OutlinedTextField(
                                value = notes,
                                onValueChange = { notes = it },
                                label = { Text("Notes / Description") },
                                placeholder = { Text("Optional details, bill number, store name...") },
                                minLines = 2,
                                maxLines = 4,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("notes_input")
                            )
                        }
                    }
                }

                // Error Banner
                if (errorMessage != null) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.errorContainer
                        ) {
                            Text(
                                text = errorMessage!!,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp)
                            )
                        }
                    }
                }

                // Save Button
                item {
                    Button(
                        onClick = {
                            val parsedAmount = Formatters.parsePositiveAmount(amountText)
                            val selectedCat = typeCategories.find { it.id == selectedCategoryId }
                                ?: typeCategories.firstOrNull()
                            when {
                                parsedAmount == null -> {
                                    errorMessage = "Please enter a valid positive amount greater than ₹0."
                                }
                                selectedCat == null -> {
                                    errorMessage = "Please select a category."
                                }
                                else -> {
                                    val cleanTitle = title.trim().ifEmpty { selectedCat.name }
                                    val member = familyMembers.find { it.id == selectedMemberId }
                                    onSave(
                                        TransactionEntity(
                                            id = editingTransaction?.id ?: 0L,
                                            title = cleanTitle,
                                            amount = parsedAmount,
                                            type = type,
                                            categoryId = selectedCat.id,
                                            categoryName = selectedCat.name,
                                            dateMillis = dateMillis,
                                            paymentMethod = paymentMethod,
                                            memberId = member?.id,
                                            memberName = member?.name,
                                            notes = notes.trim(),
                                            createdAt = editingTransaction?.createdAt ?: System.currentTimeMillis()
                                        )
                                    )
                                }
                            }
                        },
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isExpense) MaterialTheme.colorScheme.primary else IncomeGreen,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("save_transaction_button")
                    ) {
                        Text(
                            text = when {
                                editingTransaction != null -> "Update Entry"
                                isExpense -> "Save Expense"
                                else -> "Save Income"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                item { Spacer(Modifier.height(24.dp)) }
            }
        }
    }

    if (showDatePicker) {
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = dateMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { dateMillis = it }
                        showDatePicker = false
                    }
                ) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }
}

@Composable
private fun TypeToggleSegment(
    label: String,
    selected: Boolean,
    activeColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (selected) activeColor else Color.Transparent,
        modifier = modifier.height(48.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
