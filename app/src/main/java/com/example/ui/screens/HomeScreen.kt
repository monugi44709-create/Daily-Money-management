package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.TransactionEntity
import com.example.data.local.TransactionType
import com.example.ui.components.BudgetProgressRing
import com.example.ui.components.CleanCard
import com.example.ui.components.EmptyStateIllustrated
import com.example.ui.components.InteractiveDonutChart
import com.example.ui.components.MonthSelector
import com.example.ui.components.SectionHeader
import com.example.ui.components.TransactionRow
import com.example.ui.model.AlertSeverity
import com.example.ui.model.MainUiState
import com.example.ui.model.SubScreen
import com.example.ui.theme.DarkHeroGradientEnd
import com.example.ui.theme.DarkHeroGradientStart
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.HeroGradientEnd
import com.example.ui.theme.HeroGradientStart
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.SavingsBlue
import com.example.ui.theme.ThemeMode
import com.example.ui.theme.WarningAmber
import com.example.util.Formatters

@Composable
fun HomeScreen(
    state: MainUiState,
    onShiftMonth: (Int) -> Unit,
    onOpenAdd: (String) -> Unit,
    onEditTransaction: (TransactionEntity) -> Unit,
    onViewAllExpenses: () -> Unit,
    onOpenSubScreen: (SubScreen) -> Unit,
    modifier: Modifier = Modifier
) {
    val dash = state.dashboard
    val catMap = remember(state.categories) { state.categories.associateBy { it.id } }
    val darkMode = when (state.preferences.themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val warningAlerts = remember(dash.alerts) {
        dash.alerts.filter { it.severity == AlertSeverity.CRITICAL || it.severity == AlertSeverity.WARNING }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Top Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = state.preferences.familyName,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Home Money Manager",
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = { onOpenSubScreen(SubScreen.Alerts) },
                        modifier = Modifier.testTag("home_alerts_button")
                    ) {
                        BadgedBox(
                            badge = {
                                if (warningAlerts.isNotEmpty()) {
                                    Badge {
                                        Text("${warningAlerts.size}")
                                    }
                                }
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.NotificationsActive,
                                contentDescription = stringResource(R.string.cd_notifications),
                                tint = MaterialTheme.colorScheme.onBackground
                            )
                        }
                    }
                }
            }

            // Month Selector
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center
                ) {
                    MonthSelector(
                        yearMonth = state.selectedMonth,
                        onPrevious = { onShiftMonth(-1) },
                        onNext = { onShiftMonth(1) }
                    )
                }
            }

            // Hero Remaining Balance Card
            item {
                val gradient = Brush.linearGradient(
                    if (darkMode) listOf(DarkHeroGradientStart, DarkHeroGradientEnd)
                    else listOf(HeroGradientStart, HeroGradientEnd)
                )
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.extraLarge,
                    color = Color.Transparent
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(gradient, MaterialTheme.shapes.extraLarge)
                            .padding(20.dp)
                    ) {
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Remaining Balance",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = Color.White.copy(alpha = 0.85f)
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = Formatters.formatRupee(dash.remainingBalance),
                                        style = MaterialTheme.typography.displayMedium,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    val budgetCaption = if (dash.overallBudgetLimit > 0) {
                                        "Budget: ${Formatters.formatRupee(dash.overallBudgetLimit)}"
                                    } else {
                                        "Set a monthly budget to track limits"
                                    }
                                    Text(
                                        text = budgetCaption,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color.White.copy(alpha = 0.78f)
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                BudgetProgressRing(percentage = dash.budgetUsagePercent)
                            }
                            Spacer(Modifier.height(18.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                HeroSubStat(
                                    label = "Monthly Income",
                                    amount = Formatters.formatRupee(dash.totalMonthlyIncome),
                                    icon = Icons.Rounded.ArrowDownward,
                                    iconTint = Color(0xFF6EE7B7),
                                    onClick = { onOpenAdd(TransactionType.INCOME) },
                                    modifier = Modifier.weight(1f)
                                )
                                HeroSubStat(
                                    label = "Monthly Expenses",
                                    amount = Formatters.formatRupee(dash.totalMonthlyExpenses),
                                    icon = Icons.Rounded.ArrowUpward,
                                    iconTint = Color(0xFFFCA5A5),
                                    onClick = { onOpenAdd(TransactionType.EXPENSE) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }

            // Quick Actions Row
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    QuickActionPill(
                        label = "Expense",
                        icon = Icons.Rounded.Add,
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer,
                        onClick = { onOpenAdd(TransactionType.EXPENSE) },
                        testTag = "quick_add_expense"
                    )
                    QuickActionPill(
                        label = "Income",
                        icon = Icons.Rounded.AccountBalanceWallet,
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        onClick = { onOpenAdd(TransactionType.INCOME) },
                        testTag = "quick_add_income"
                    )
                    QuickActionPill(
                        label = "Budgets",
                        icon = Icons.Rounded.PieChart,
                        containerColor = MaterialTheme.colorScheme.surface,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        onClick = { onOpenSubScreen(SubScreen.Budgets) },
                        testTag = "quick_budgets"
                    )
                    QuickActionPill(
                        label = "Bills",
                        icon = Icons.Rounded.ReceiptLong,
                        containerColor = MaterialTheme.colorScheme.surface,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        onClick = { onOpenSubScreen(SubScreen.Bills) },
                        testTag = "quick_bills"
                    )
                    QuickActionPill(
                        label = "Savings",
                        icon = Icons.Rounded.Savings,
                        containerColor = MaterialTheme.colorScheme.surface,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        onClick = { onOpenSubScreen(SubScreen.Savings) },
                        testTag = "quick_savings"
                    )
                    QuickActionPill(
                        label = "Family",
                        icon = Icons.Rounded.Group,
                        containerColor = MaterialTheme.colorScheme.surface,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        onClick = { onOpenSubScreen(SubScreen.Family) },
                        testTag = "quick_family"
                    )
                }
            }

            // Active Alert Banner (if any 80%/100% budget alert or bill due)
            if (warningAlerts.isNotEmpty()) {
                item {
                    val topAlert = warningAlerts.first()
                    val isCrit = topAlert.severity == AlertSeverity.CRITICAL
                    val tint = if (isCrit) ExpenseRed else WarningAmber
                    CleanCard(
                        onClick = { onOpenSubScreen(SubScreen.Alerts) },
                        containerColor = tint.copy(alpha = 0.08f)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.WarningAmber,
                                contentDescription = topAlert.categoryLabel,
                                tint = tint,
                                modifier = Modifier.size(26.dp)
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = topAlert.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = topAlert.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (warningAlerts.size > 1) {
                                Surface(
                                    shape = CircleShape,
                                    color = tint.copy(alpha = 0.16f)
                                ) {
                                    Text(
                                        text = "+${warningAlerts.size - 1}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = tint,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 2x2 KPI Grid
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        MetricTile(
                            label = "Total Savings",
                            value = Formatters.formatRupee(dash.totalSavings),
                            subtitle = "${state.savingsGoals.size} active goal${if (state.savingsGoals.size == 1) "" else "s"}",
                            icon = Icons.Rounded.Savings,
                            accent = SavingsBlue,
                            onClick = { onOpenSubScreen(SubScreen.Savings) },
                            modifier = Modifier.weight(1f)
                        )
                        MetricTile(
                            label = "Today's Expenses",
                            value = Formatters.formatRupee(dash.todayExpenses),
                            subtitle = Formatters.formatDate(System.currentTimeMillis()),
                            icon = Icons.Rounded.Today,
                            accent = ExpenseRed,
                            onClick = onViewAllExpenses,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        MetricTile(
                            label = "This Month Spent",
                            value = Formatters.formatRupee(dash.thisMonthExpenses),
                            subtitle = Formatters.formatMonthYearLabel(Formatters.currentYearMonth()),
                            icon = Icons.Rounded.CalendarMonth,
                            accent = IncomeGreen,
                            onClick = onViewAllExpenses,
                            modifier = Modifier.weight(1f)
                        )
                        MetricTile(
                            label = "Pending Bills",
                            value = Formatters.formatRupee(dash.pendingBillsAmount),
                            subtitle = "${dash.pendingBillsCount} unpaid bill${if (dash.pendingBillsCount == 1) "" else "s"}",
                            icon = Icons.Rounded.ReceiptLong,
                            accent = WarningAmber,
                            onClick = { onOpenSubScreen(SubScreen.Bills) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Budget Usage Bar Card
            item {
                CleanCard(onClick = { onOpenSubScreen(SubScreen.Budgets) }) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Budget Usage",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            val pctLabel = "${dash.budgetUsagePercent.toInt().coerceAtLeast(0)}%"
                            val pctColor = when {
                                dash.budgetUsagePercent >= 100f -> ExpenseRed
                                dash.budgetUsagePercent >= 80f -> WarningAmber
                                else -> MaterialTheme.colorScheme.primary
                            }
                            Text(
                                text = pctLabel,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = pctColor
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        val barProgress = (dash.budgetUsagePercent / 100f).coerceIn(0f, 1f)
                        val barColor = when {
                            dash.budgetUsagePercent >= 100f -> ExpenseRed
                            dash.budgetUsagePercent >= 80f -> WarningAmber
                            else -> MaterialTheme.colorScheme.primary
                        }
                        LinearProgressIndicator(
                            progress = { barProgress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp)
                                .clip(RoundedCornerShape(10.dp)),
                            color = barColor,
                            trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            strokeCap = StrokeCap.Round
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Spent ${Formatters.formatRupee(dash.totalMonthlyExpenses)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = if (dash.overallBudgetLimit > 0) {
                                    "of ${Formatters.formatRupee(dash.overallBudgetLimit)}"
                                } else {
                                    "Tap to set budget"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            // Category Breakdown Chart
            if (dash.topCategories.isNotEmpty()) {
                item {
                    SectionHeader(title = "Spending Breakdown")
                }
                item {
                    CleanCard {
                        Box(modifier = Modifier.padding(16.dp)) {
                            InteractiveDonutChart(items = dash.topCategories, chartSize = 180.dp)
                        }
                    }
                }
            }

            // Upcoming Bills Strip
            if (dash.upcomingBills.isNotEmpty()) {
                item {
                    SectionHeader(
                        title = "Upcoming Bills",
                        actionLabel = "Manage",
                        onAction = { onOpenSubScreen(SubScreen.Bills) }
                    )
                }
                items(dash.upcomingBills, key = { "bill_${it.id}" }) { bill ->
                    val days = Formatters.daysUntil(bill.dueDateMillis)
                    val dueBadgeColor = when {
                        days < 0 -> ExpenseRed
                        days <= 3 -> WarningAmber
                        else -> MaterialTheme.colorScheme.primary
                    }
                    val dueText = when {
                        days < 0 -> "Overdue by ${-days}d"
                        days == 0 -> "Due today"
                        days == 1 -> "Due tomorrow"
                        else -> "Due in ${days}d"
                    }
                    CleanCard(onClick = { onOpenSubScreen(SubScreen.Bills) }) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(dueBadgeColor.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ReceiptLong,
                                    contentDescription = bill.billType,
                                    tint = dueBadgeColor,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = bill.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${bill.billType} • ${Formatters.formatDate(bill.dueDateMillis)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = Formatters.formatRupee(bill.amount),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = dueText,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = dueBadgeColor,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }

            // Recent Transactions
            item {
                SectionHeader(
                    title = "Recent Activity",
                    actionLabel = if (dash.recentTransactions.isNotEmpty()) "See All" else null,
                    onAction = onViewAllExpenses
                )
            }

            if (dash.recentTransactions.isEmpty()) {
                item {
                    CleanCard {
                        EmptyStateIllustrated(
                            title = "Welcome to your family ledger",
                            subtitle = "Add your first income or household expense to see live balances, budgets, and reports.",
                            actionLabel = "Add First Entry",
                            onAction = { onOpenAdd(TransactionType.EXPENSE) },
                            showIllustration = true
                        )
                    }
                }
            } else {
                items(dash.recentTransactions, key = { "recent_${it.id}" }) { tx ->
                    TransactionRow(
                        tx = tx,
                        category = catMap[tx.categoryId],
                        onClick = { onEditTransaction(tx) }
                    )
                }
            }

            item { Spacer(Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun HeroSubStat(
    label: String,
    amount: String,
    icon: ImageVector,
    iconTint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = Color.White.copy(alpha = 0.14f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = iconTint,
                    modifier = Modifier.size(16.dp)
                )
            }
            Spacer(Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.8f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = amount,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun QuickActionPill(
    label: String,
    icon: ImageVector,
    containerColor: Color,
    contentColor: Color,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = containerColor,
        border = if (containerColor == MaterialTheme.colorScheme.surface) {
            BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        } else null,
        modifier = Modifier
            .height(48.dp)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = contentColor,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = contentColor,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun MetricTile(
    label: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    CleanCard(modifier = modifier, onClick = onClick) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(accent.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = label,
                        tint = accent,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
