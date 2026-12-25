package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.SavingsGoalEntity
import com.example.ui.components.CleanCard
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.EmptyStateIllustrated
import com.example.ui.components.SectionHeader
import com.example.ui.components.SubScreenTopBar
import com.example.ui.model.MainUiState
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.SavingsBlue
import com.example.util.Formatters

private val GoalColors = listOf(0xFF0B6E4FL, 0xFF0284C7L, 0xFF7C3AEDL, 0xFFD97706L, 0xFF0D9488L)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SavingsScreen(
    state: MainUiState,
    onSaveGoal: (SavingsGoalEntity) -> Unit,
    onDeleteGoal: (SavingsGoalEntity) -> Unit,
    onRecordEntry: (SavingsGoalEntity, Double, Boolean, Long, String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    var showGoalDialog by remember { mutableStateOf(false) }
    var editingGoal by remember { mutableStateOf<SavingsGoalEntity?>(null) }
    var movementTarget by remember { mutableStateOf<Pair<SavingsGoalEntity, Boolean>?>(null) } // goal, isDeposit
    var deleteCandidate by remember { mutableStateOf<SavingsGoalEntity?>(null) }

    val totalSaved = remember(state.savingsGoals) { state.savingsGoals.sumOf { it.currentAmount } }
    val totalTarget = remember(state.savingsGoals) { state.savingsGoals.sumOf { it.targetAmount } }

    Scaffold(
        modifier = modifier,
        topBar = {
            SubScreenTopBar(title = "Savings Goals", onBack = onBack)
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editingGoal = null
                    showGoalDialog = true
                },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("add_goal_fab")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Add savings goal")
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
                // Total Savings Summary Card
                item {
                    CleanCard(containerColor = SavingsBlue.copy(alpha = 0.1f)) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            Text(
                                text = "Total Family Savings",
                                style = MaterialTheme.typography.labelLarge,
                                color = SavingsBlue
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = Formatters.formatRupee(totalSaved),
                                style = MaterialTheme.typography.displayMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (totalTarget > 0) {
                                Spacer(Modifier.height(8.dp))
                                val ratio = (totalSaved / totalTarget).toFloat().coerceIn(0f, 1f)
                                LinearProgressIndicator(
                                    progress = { ratio },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(8.dp)),
                                    color = SavingsBlue,
                                    trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    strokeCap = StrokeCap.Round
                                )
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = "${(ratio * 100).toInt()}% of ${Formatters.formatRupee(totalTarget)} total goal",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                if (state.savingsGoals.isEmpty()) {
                    item {
                        CleanCard {
                            EmptyStateIllustrated(
                                title = "No savings goals yet",
                                subtitle = "Create goals like Emergency Fund, Education, Home Down Payment, or Vacation and track deposits.",
                                actionLabel = "Create Savings Goal",
                                onAction = {
                                    editingGoal = null
                                    showGoalDialog = true
                                },
                                showIllustration = false,
                                icon = Icons.Rounded.Savings
                            )
                        }
                    }
                } else {
                    items(state.savingsGoals, key = { it.id }) { goal ->
                        val ratio = if (goal.targetAmount > 0) (goal.currentAmount / goal.targetAmount).toFloat() else 0f
                        val pct = (ratio * 100).toInt()
                        val goalColor = Color(goal.colorHex)
                        CleanCard {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(goalColor.copy(alpha = 0.14f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Rounded.Savings, contentDescription = null, tint = goalColor)
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(goal.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                        val sub = buildString {
                                            append("$pct% reached")
                                            if (goal.targetDateMillis != null) {
                                                append(" • By ${Formatters.formatDate(goal.targetDateMillis)}")
                                            }
                                        }
                                        Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    IconButton(onClick = { editingGoal = goal; showGoalDialog = true }) {
                                        Icon(Icons.Rounded.Edit, contentDescription = stringResource(R.string.cd_edit), modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(onClick = { deleteCandidate = goal }) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = stringResource(R.string.cd_delete), tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                                    }
                                }
                                Spacer(Modifier.height(10.dp))
                                LinearProgressIndicator(
                                    progress = { ratio.coerceIn(0f, 1f) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(10.dp)
                                        .clip(RoundedCornerShape(10.dp)),
                                    color = goalColor,
                                    trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    strokeCap = StrokeCap.Round
                                )
                                Spacer(Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        "Saved: ${Formatters.formatRupee(goal.currentAmount)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        "Target: ${Formatters.formatRupee(goal.targetAmount)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Spacer(Modifier.height(12.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Button(
                                        onClick = { movementTarget = goal to true },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Rounded.ArrowDownward, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Deposit")
                                    }
                                    OutlinedButton(
                                        onClick = { movementTarget = goal to false },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Rounded.ArrowUpward, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Withdraw")
                                    }
                                }
                            }
                        }
                    }
                }

                // Recent Savings Activity
                if (state.savingsEntries.isNotEmpty()) {
                    item { SectionHeader(title = "Recent Savings Activity") }
                    items(state.savingsEntries.take(10), key = { "se_${it.id}" }) { entry ->
                        val goalTitle = state.savingsGoals.find { it.id == entry.goalId }?.title ?: "Savings Goal"
                        CleanCard {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (entry.isDeposit) Icons.Rounded.ArrowDownward else Icons.Rounded.ArrowUpward,
                                    contentDescription = if (entry.isDeposit) "Deposit" else "Withdrawal",
                                    tint = if (entry.isDeposit) IncomeGreen else ExpenseRed,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(goalTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                    Text(
                                        "${if (entry.isDeposit) "Deposit" else "Withdrawal"} • ${Formatters.formatDate(entry.dateMillis)}${if (entry.notes.isNotBlank()) " • ${entry.notes}" else ""}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    "${if (entry.isDeposit) "+" else "-"}${Formatters.formatRupee(entry.amount)}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (entry.isDeposit) IncomeGreen else ExpenseRed
                                )
                            }
                        }
                    }
                }
                item { Spacer(Modifier.height(72.dp)) }
            }
        }
    }

    if (showGoalDialog) {
        var title by remember(editingGoal) { mutableStateOf(editingGoal?.title ?: "") }
        var targetText by remember(editingGoal) {
            mutableStateOf(editingGoal?.let { if (it.targetAmount % 1.0 == 0.0) it.targetAmount.toLong().toString() else it.targetAmount.toString() } ?: "")
        }
        var targetDate by remember(editingGoal) { mutableStateOf(editingGoal?.targetDateMillis) }
        var notes by remember(editingGoal) { mutableStateOf(editingGoal?.notes ?: "") }
        var showDatePicker by remember { mutableStateOf(false) }
        var error by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showGoalDialog = false },
            title = { Text(if (editingGoal == null) "New Savings Goal" else "Edit Savings Goal") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it; error = null },
                        label = { Text("Goal Name") },
                        placeholder = { Text("e.g., Emergency Fund, Gold, School") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("goal_title_input")
                    )
                    OutlinedTextField(
                        value = targetText,
                        onValueChange = { targetText = it.filter { c -> c.isDigit() || c == '.' }; error = null },
                        label = { Text("Target Amount (₹)") },
                        prefix = { Text("₹ ") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth().testTag("goal_target_input")
                    )
                    OutlinedButton(
                        onClick = { showDatePicker = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.CalendarToday, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(targetDate?.let { "Target Date: ${Formatters.formatDate(it)}" } ?: "Set Target Date (Optional)")
                    }
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("Notes (Optional)") },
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
                        val target = Formatters.parsePositiveAmount(targetText)
                        when {
                            title.trim().isEmpty() -> error = "Enter a goal name"
                            target == null -> error = "Enter a valid positive target"
                            else -> {
                                onSaveGoal(
                                    SavingsGoalEntity(
                                        id = editingGoal?.id ?: 0L,
                                        title = title.trim(),
                                        targetAmount = target,
                                        currentAmount = editingGoal?.currentAmount ?: 0.0,
                                        targetDateMillis = targetDate,
                                        colorHex = editingGoal?.colorHex ?: GoalColors[state.savingsGoals.size % GoalColors.size],
                                        notes = notes.trim()
                                    )
                                )
                                showGoalDialog = false
                            }
                        }
                    },
                    modifier = Modifier.testTag("save_goal_button")
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showGoalDialog = false }) { Text("Cancel") }
            }
        )

        if (showDatePicker) {
            val dpState = rememberDatePickerState(initialSelectedDateMillis = targetDate ?: System.currentTimeMillis())
            DatePickerDialog(
                onDismissRequest = { showDatePicker = false },
                confirmButton = {
                    TextButton(onClick = {
                        targetDate = dpState.selectedDateMillis
                        showDatePicker = false
                    }) { Text("OK") }
                },
                dismissButton = { TextButton(onClick = { showDatePicker = false }) { Text("Cancel") } }
            ) { DatePicker(state = dpState) }
        }
    }

    movementTarget?.let { (goal, isDeposit) ->
        var amountText by remember { mutableStateOf("") }
        var notes by remember { mutableStateOf("") }
        var error by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { movementTarget = null },
            title = { Text("${if (isDeposit) "Deposit to" else "Withdraw from"} ${goal.title}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Current Balance: ${Formatters.formatRupee(goal.currentAmount)}", style = MaterialTheme.typography.labelLarge)
                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { amountText = it.filter { c -> c.isDigit() || c == '.' }; error = null },
                        label = { Text("Amount (₹)") },
                        prefix = { Text("₹ ") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth().testTag("savings_movement_amount")
                    )
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("Notes (Optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (error != null) {
                        Text(error!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val amt = Formatters.parsePositiveAmount(amountText)
                    when {
                        amt == null -> error = "Enter a valid positive amount"
                        !isDeposit && amt > goal.currentAmount -> error = "Cannot withdraw more than saved balance"
                        else -> {
                            onRecordEntry(goal, amt, isDeposit, System.currentTimeMillis(), notes.trim())
                            movementTarget = null
                        }
                    }
                }) { Text(if (isDeposit) "Deposit" else "Withdraw") }
            },
            dismissButton = {
                TextButton(onClick = { movementTarget = null }) { Text("Cancel") }
            }
        )
    }

    deleteCandidate?.let { goal ->
        ConfirmDeleteDialog(
            title = "Delete Savings Goal?",
            message = "Delete \"${goal.title}\" and its deposit/withdrawal history?",
            onConfirm = {
                onDeleteGoal(goal)
                deleteCandidate = null
            },
            onDismiss = { deleteCandidate = null }
        )
    }
}
