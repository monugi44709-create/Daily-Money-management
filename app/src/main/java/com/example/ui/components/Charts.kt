package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.model.CategorySpend
import com.example.ui.model.ComparisonBarPoint
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.WarningAmber
import com.example.util.Formatters
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.hypot

@Composable
fun InteractiveDonutChart(
    items: List<CategorySpend>,
    modifier: Modifier = Modifier,
    chartSize: Dp = 190.dp,
    strokeWidth: Dp = 28.dp
) {
    var selectedIndex by remember(items) { mutableStateOf(-1) }
    val total = remember(items) { items.sumOf { it.amount } }
    val selected = items.getOrNull(selectedIndex)
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHigh

    Column(modifier = modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier.size(chartSize),
            contentAlignment = Alignment.Center
        ) {
            Canvas(
                modifier = Modifier
                    .size(chartSize)
                    .pointerInput(items) {
                        detectTapGestures { offset ->
                            val cx = size.width / 2f
                            val cy = size.height / 2f
                            val dx = offset.x - cx
                            val dy = offset.y - cy
                            val dist = hypot(dx, dy)
                            val radius = minOf(cx, cy)
                            val strokePx = strokeWidth.toPx()
                            if (dist < radius - strokePx * 1.4f || dist > radius + 10f) {
                                selectedIndex = -1
                                return@detectTapGestures
                            }
                            var angle = (atan2(dy.toDouble(), dx.toDouble()) * 180.0 / PI).toFloat() + 90f
                            if (angle < 0f) angle += 360f
                            var running = 0f
                            items.forEachIndexed { idx, item ->
                                val sweep = if (total > 0) (item.amount / total * 360.0).toFloat() else 0f
                                if (angle in running..(running + sweep)) {
                                    selectedIndex = if (selectedIndex == idx) -1 else idx
                                    return@detectTapGestures
                                }
                                running += sweep
                            }
                        }
                    }
            ) {
                val strokePx = strokeWidth.toPx()
                val diameter = minOf(size.width, size.height) - strokePx * 1.25f
                val topLeft = Offset((size.width - diameter) / 2f, (size.height - diameter) / 2f)
                val arcSize = Size(diameter, diameter)

                if (items.isEmpty() || total <= 0.0) {
                    drawArc(
                        color = trackColor,
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokePx, cap = StrokeCap.Butt)
                    )
                } else {
                    var startAngle = -90f
                    val gap = if (items.size > 1) 2.2f else 0f
                    items.forEachIndexed { idx, item ->
                        val sweep = (item.amount / total * 360.0).toFloat()
                        val isSel = idx == selectedIndex
                        val activeStroke = if (isSel) strokePx * 1.2f else strokePx
                        drawArc(
                            color = Color(item.colorHex),
                            startAngle = startAngle + gap / 2f,
                            sweepAngle = (sweep - gap).coerceAtLeast(1f),
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = activeStroke, cap = StrokeCap.Butt)
                        )
                        startAngle += sweep
                    }
                }
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = selected?.categoryName?.take(14) ?: "Total Spent",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = Formatters.formatRupee(selected?.amount ?: total),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (selected != null) {
                    Text(
                        text = "${selected.percentage.toInt()}% of spend",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(selected.colorHex)
                    )
                }
            }
        }

        if (items.isNotEmpty()) {
            Spacer(Modifier.height(14.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items.take(6).forEachIndexed { idx, item ->
                    val isSel = idx == selectedIndex
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                if (isSel) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                                else Color.Transparent
                            )
                            .clickable { selectedIndex = if (isSel) -1 else idx }
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .clip(CircleShape)
                                .background(Color(item.colorHex))
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = item.categoryName,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${item.percentage.toInt()}%",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = Formatters.formatRupee(item.amount),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun IncomeExpenseBarChart(
    points: List<ComparisonBarPoint>,
    modifier: Modifier = Modifier
) {
    val maxVal = remember(points) {
        points.maxOfOrNull { maxOf(it.income, it.expense) }?.coerceAtLeast(1.0) ?: 1.0
    }
    var selectedIdx by remember(points) { mutableStateOf(-1) }
    val selectedPoint = points.getOrNull(selectedIdx)
    val gridColor = MaterialTheme.colorScheme.outlineVariant

    Column(modifier = modifier.fillMaxWidth()) {
        // Legend
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(10.dp).clip(CircleShape).background(IncomeGreen))
                Spacer(Modifier.width(6.dp))
                Text("Income", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.width(14.dp))
                Box(Modifier.size(10.dp).clip(CircleShape).background(ExpenseRed))
                Spacer(Modifier.width(6.dp))
                Text("Expense", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (selectedPoint != null) {
                Text(
                    text = "${selectedPoint.label}: ${Formatters.formatRupeeCompact(selectedPoint.income)} / ${Formatters.formatRupeeCompact(selectedPoint.expense)}",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
        Spacer(Modifier.height(14.dp))

        Box(modifier = Modifier.fillMaxWidth()) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(170.dp)
                    .pointerInput(points) {
                        detectTapGestures { offset ->
                            if (points.isEmpty()) return@detectTapGestures
                            val groupWidth = size.width.toFloat() / points.size
                            val idx = (offset.x / groupWidth).toInt().coerceIn(0, points.lastIndex)
                            selectedIdx = if (selectedIdx == idx) -1 else idx
                        }
                    }
            ) {
                val h = size.height
                val w = size.width
                // Draw subtle horizontal guide lines
                listOf(0.25f, 0.5f, 0.75f, 1f).forEach { frac ->
                    val y = h * (1f - frac)
                    drawLine(
                        color = gridColor,
                        start = Offset(0f, y),
                        end = Offset(w, y),
                        strokeWidth = 1f
                    )
                }

                if (points.isNotEmpty()) {
                    val groupWidth = w / points.size
                    val barWidth = (groupWidth * 0.28f).coerceIn(6.dp.toPx(), 18.dp.toPx())
                    val gap = 3.dp.toPx()

                    points.forEachIndexed { idx, pt ->
                        val centerX = groupWidth * idx + groupWidth / 2f
                        val incHeight = ((pt.income / maxVal).toFloat() * h).coerceAtLeast(if (pt.income > 0) 4.dp.toPx() else 0f)
                        val expHeight = ((pt.expense / maxVal).toFloat() * h).coerceAtLeast(if (pt.expense > 0) 4.dp.toPx() else 0f)
                        val radius = CornerRadius(4.dp.toPx(), 4.dp.toPx())

                        if (incHeight > 0f) {
                            drawRoundRect(
                                color = if (selectedIdx == -1 || selectedIdx == idx) IncomeGreen else IncomeGreen.copy(alpha = 0.35f),
                                topLeft = Offset(centerX - barWidth - gap / 2f, h - incHeight),
                                size = Size(barWidth, incHeight),
                                cornerRadius = radius
                            )
                        }
                        if (expHeight > 0f) {
                            drawRoundRect(
                                color = if (selectedIdx == -1 || selectedIdx == idx) ExpenseRed else ExpenseRed.copy(alpha = 0.35f),
                                topLeft = Offset(centerX + gap / 2f, h - expHeight),
                                size = Size(barWidth, expHeight),
                                cornerRadius = radius
                            )
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            points.forEachIndexed { idx, pt ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { selectedIdx = if (selectedIdx == idx) -1 else idx },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (points.size > 8) pt.label.take(1) else pt.label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (selectedIdx == idx) FontWeight.Bold else FontWeight.Normal,
                        color = if (selectedIdx == idx) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
fun BudgetProgressRing(
    percentage: Float,
    size: Dp = 76.dp,
    strokeWidth: Dp = 8.dp
) {
    val clamped = (percentage / 100f).coerceIn(0f, 1f)
    val ringColor = when {
        percentage >= 100f -> ExpenseRed
        percentage >= 80f -> WarningAmber
        else -> Color(0xFF34D399)
    }
    Box(modifier = Modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.size(size)) {
            val stroke = Stroke(width = strokeWidth.toPx(), cap = StrokeCap.Round)
            drawArc(
                color = Color.White.copy(alpha = 0.22f),
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                style = stroke
            )
            drawArc(
                color = ringColor,
                startAngle = -90f,
                sweepAngle = clamped * 360f,
                useCenter = false,
                style = stroke
            )
        }
        Text(
            text = "${percentage.toInt().coerceAtLeast(0)}%",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = Color.White
        )
    }
}
