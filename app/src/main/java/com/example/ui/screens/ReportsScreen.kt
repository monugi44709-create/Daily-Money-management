package com.example.ui.screens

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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.TransactionEntity
import com.example.ui.components.CleanCard
import com.example.ui.components.EmptyStateIllustrated
import com.example.ui.components.IncomeExpenseBarChart
import com.example.ui.components.InteractiveDonutChart
import com.example.ui.components.MonthSelector
import com.example.ui.components.SectionHeader
import com.example.ui.model.MainUiState
import com.example.ui.model.ReportPeriod
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.SavingsBlue
import com.example.util.CategoryIcons
import com.example.util.Formatters

@Composable
fun ReportsScreen(
    state: MainUiState,
    onSelectPeriod: (ReportPeriod) -> Unit,
    onShiftMonth: (Int) -> Unit,
    onExportPdf: (List<TransactionEntity>, String, String) -> Unit,
    onExportCsv: (List<TransactionEntity>, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val report = state.report

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Text(
                    text = "Reports & Analytics",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            // Period Selector Chips
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ReportPeriod.entries.forEach { period ->
                        FilterChip(
                            selected = report.period == period,
                            onClick = { onSelectPeriod(period) },
                            label = { Text(period.label) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("report_period_${period.name}")
                        )
                    }
                }
            }

            // Month/Year navigation for Monthly & Yearly
            if (report.period == ReportPeriod.MONTHLY || report.period == ReportPeriod.YEARLY) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center
                    ) {
                        MonthSelector(
                            yearMonth = state.selectedMonth,
                            onPrevious = {
                                onShiftMonth(if (report.period == ReportPeriod.YEARLY) -12 else -1)
                            },
                            onNext = {
                                onShiftMonth(if (report.period == ReportPeriod.YEARLY) 12 else 1)
                            }
                        )
                    }
                }
            } else {
                item {
                    Text(
                        text = report.periodLabel,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            // KPI Summary Card
            item {
                CleanCard {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        ReportKpi(
                            label = "Total Income",
                            value = Formatters.formatRupee(report.totalIncome),
                            color = IncomeGreen,
                            modifier = Modifier.weight(1f)
                        )
                        ReportKpi(
                            label = "Total Expenses",
                            value = Formatters.formatRupee(report.totalExpense),
                            color = ExpenseRed,
                            modifier = Modifier.weight(1f)
                        )
                        ReportKpi(
                            label = "Net Balance",
                            value = Formatters.formatRupee(report.netSavings),
                            color = if (report.netSavings >= 0) SavingsBlue else ExpenseRed,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Export Buttons Row
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            onExportPdf(
                                report.filteredTransactions,
                                "${report.period.label} Financial Report",
                                report.periodLabel
                            )
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("export_report_pdf")
                    ) {
                        Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Export PDF")
                    }
                    OutlinedButton(
                        onClick = {
                            onExportCsv(
                                report.filteredTransactions,
                                "${report.period.label} Report - ${report.periodLabel}"
                            )
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("export_report_csv")
                    ) {
                        Icon(Icons.Rounded.TableChart, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Excel (CSV)")
                    }
                }
            }

            // Bar Chart Comparison
            item {
                SectionHeader(
                    title = when (report.period) {
                        ReportPeriod.MONTHLY -> "Monthly Comparison"
                        ReportPeriod.YEARLY -> "Year-Round Breakdown"
                        ReportPeriod.WEEKLY -> "Daily This Week"
                        ReportPeriod.DAILY -> "Today's Cash Flow"
                    }
                )
            }
            item {
                CleanCard {
                    Box(modifier = Modifier.padding(16.dp)) {
                        IncomeExpenseBarChart(points = report.comparisonPoints)
                    }
                }
            }

            // Donut Pie Chart Category Breakdown
            item { SectionHeader(title = "Category-wise Expenses") }
            if (report.categorySpends.isEmpty()) {
                item {
                    CleanCard {
                        EmptyStateIllustrated(
                            title = "No expenses for ${report.periodLabel}",
                            subtitle = "Add expenses in this period to unlock interactive pie charts and spending insights.",
                            showIllustration = false,
                            icon = Icons.Rounded.Assessment
                        )
                    }
                }
            } else {
                item {
                    CleanCard {
                        Box(modifier = Modifier.padding(16.dp)) {
                            InteractiveDonutChart(items = report.categorySpends, chartSize = 200.dp)
                        }
                    }
                }

                // Highest Spending Categories List
                item { SectionHeader(title = "Highest Spending Categories") }
                itemsIndexed(report.categorySpends, key = { _, item -> "top_${item.categoryId}" }) { idx, cs ->
                    val catColor = Color(cs.colorHex)
                    CleanCard {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(catColor.copy(alpha = 0.14f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = CategoryIcons.resolve(cs.iconKey),
                                        contentDescription = cs.categoryName,
                                        tint = catColor,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${idx + 1}. ${cs.categoryName}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${String.format(java.util.Locale.ENGLISH, "%.1f", cs.percentage)}% of total spending",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = Formatters.formatRupee(cs.amount),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            LinearProgressIndicator(
                                progress = { (cs.percentage / 100f).coerceIn(0f, 1f) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(7.dp)),
                                color = catColor,
                                trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                strokeCap = StrokeCap.Round
                            )
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(18.dp)) }
        }
    }
}

@Composable
private fun ReportKpi(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
