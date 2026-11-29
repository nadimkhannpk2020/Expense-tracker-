package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.model.CurrencyOption
import com.example.ui.theme.RupeeFlowChartPalette
import com.example.ui.theme.RupeeFlowThemeTokens
import com.example.util.CurrencyFormatter
import com.example.viewmodel.CategoryBreakdownItem
import com.example.viewmodel.MonthlyTrendPoint
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Interactive thick Donut Chart faithfully matching Screenshot 1's Category Breakdown visual design.
 */
@Composable
fun CategoryDonutChart(
    items: List<CategoryBreakdownItem>,
    currency: CurrencyOption,
    modifier: Modifier = Modifier,
    chartSize: Dp = 210.dp,
    strokeWidth: Dp = 28.dp,
    showLegend: Boolean = true
) {
    val tokens = RupeeFlowThemeTokens.colors
    var selectedIndex by remember(items) { mutableIntStateOf(0) }
    val activeItem = items.getOrNull(selectedIndex.coerceIn(0, (items.size - 1).coerceAtLeast(0)))

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier.size(chartSize),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.size(chartSize)) {
                val strokePx = strokeWidth.toPx()
                val arcSize = Size(size.width - strokePx, size.height - strokePx)
                val topLeft = Offset(strokePx / 2f, strokePx / 2f)

                if (items.isEmpty()) {
                    drawArc(
                        color = tokens.pill,
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokePx, cap = StrokeCap.Butt)
                    )
                } else {
                    val total = items.sumOf { it.amount }.coerceAtLeast(0.01)
                    var startAngle = -90f
                    val gapDegrees = if (items.size > 1) 2.2f else 0f
                    items.forEachIndexed { idx, item ->
                        val sweep = ((item.amount / total) * 360.0).toFloat()
                        val color = RupeeFlowChartPalette[idx % RupeeFlowChartPalette.size]
                        val isSelected = idx == selectedIndex
                        drawArc(
                            color = color,
                            startAngle = startAngle + gapDegrees / 2f,
                            sweepAngle = (sweep - gapDegrees).coerceAtLeast(2f),
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(
                                width = if (isSelected) strokePx * 1.12f else strokePx,
                                cap = StrokeCap.Butt
                            )
                        )
                        startAngle += sweep
                    }
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(horizontal = 36.dp)
            ) {
                Text(
                    text = if (items.isEmpty()) "NO DATA" else if (selectedIndex == 0) "TOP SPENT" else "SELECTED",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = activeItem?.categoryName?.substringBefore(" &") ?: "Add Expense",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
                if (activeItem != null) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "${CurrencyFormatter.format(activeItem.amount, currency, includeDecimals = false)} (${activeItem.percentage.roundToInt()}%)",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        if (showLegend && items.isNotEmpty()) {
            Spacer(modifier = Modifier.height(16.dp))
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items.take(5).forEachIndexed { idx, item ->
                    val color = RupeeFlowChartPalette[idx % RupeeFlowChartPalette.size]
                    val isSelected = idx == selectedIndex
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isSelected) tokens.mintSoftSurface else Color.Transparent)
                            .clickable { selectedIndex = idx }
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(color)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = item.categoryName,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${item.percentage.roundToInt()}%",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(end = 10.dp)
                        )
                        Text(
                            text = CurrencyFormatter.format(item.amount, currency, includeDecimals = false),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}

/**
 * Interactive Grouped Bar Chart comparing Monthly Income vs Expense.
 */
@Composable
fun IncomeExpenseBarChart(
    points: List<MonthlyTrendPoint>,
    currency: CurrencyOption,
    modifier: Modifier = Modifier
) {
    val tokens = RupeeFlowThemeTokens.colors
    var selectedIdx by remember(points) { mutableIntStateOf((points.size - 1).coerceAtLeast(0)) }
    val maxVal = max(
        points.maxOfOrNull { max(it.income, it.expense) } ?: 1.0,
        1.0
    )

    Column(modifier = modifier.fillMaxWidth()) {
        val active = points.getOrNull(selectedIdx)
        if (active != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(tokens.pill)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = active.monthLabel,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "In: ${CurrencyFormatter.formatCompact(active.income, currency)}",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = tokens.positive
                    )
                    Text(
                        text = "Out: ${CurrencyFormatter.formatCompact(active.expense, currency)}",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = tokens.negative
                    )
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
        }

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(160.dp)
        ) {
            if (points.isEmpty()) return@Canvas
            val groupWidth = size.width / points.size
            val barWidth = (groupWidth * 0.28f).coerceAtMost(24.dp.toPx())
            val gap = 4.dp.toPx()
            val chartHeight = size.height - 12.dp.toPx()

            // Subtle horizontal grid lines
            for (i in 0..3) {
                val y = chartHeight * (i / 3f)
                drawLine(
                    color = tokens.border.copy(alpha = 0.55f),
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 1.dp.toPx()
                )
            }

            points.forEachIndexed { idx, pt ->
                val centerX = groupWidth * idx + groupWidth / 2f
                val incH = ((pt.income / maxVal) * chartHeight).toFloat().coerceAtLeast(if (pt.income > 0) 4f else 0f)
                val expH = ((pt.expense / maxVal) * chartHeight).toFloat().coerceAtLeast(if (pt.expense > 0) 4f else 0f)
                val alpha = if (idx == selectedIdx) 1f else 0.72f

                // Income bar
                if (incH > 0f) {
                    drawRoundRect(
                        color = tokens.positive.copy(alpha = alpha),
                        topLeft = Offset(centerX - barWidth - gap / 2f, chartHeight - incH),
                        size = Size(barWidth, incH),
                        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                    )
                }
                // Expense bar
                if (expH > 0f) {
                    drawRoundRect(
                        color = tokens.negative.copy(alpha = alpha),
                        topLeft = Offset(centerX + gap / 2f, chartHeight - expH),
                        size = Size(barWidth, expH),
                        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            points.forEachIndexed { idx, pt ->
                val isSelected = idx == selectedIdx
                Text(
                    text = pt.monthLabel,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                    ),
                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { selectedIdx = idx }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }
    }
}

/**
 * Interactive Multi-Series Financial Trend Line Chart.
 */
@Composable
fun MonthlyTrendLineChart(
    points: List<MonthlyTrendPoint>,
    currency: CurrencyOption,
    modifier: Modifier = Modifier
) {
    val tokens = RupeeFlowThemeTokens.colors
    val maxVal = max(points.maxOfOrNull { max(it.income, it.expense) } ?: 1.0, 1.0)

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ChartLegendDot(color = tokens.positive, label = "Income")
            ChartLegendDot(color = tokens.negative, label = "Expenses")
        }
        Spacer(modifier = Modifier.height(12.dp))

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(150.dp)
        ) {
            if (points.size < 2) return@Canvas
            val padX = 16.dp.toPx()
            val usableW = size.width - padX * 2
            val usableH = size.height - 16.dp.toPx()
            val stepX = usableW / (points.size - 1)

            // Grid lines
            for (i in 0..3) {
                val y = usableH * (i / 3f) + 6.dp.toPx()
                drawLine(
                    color = tokens.border.copy(alpha = 0.5f),
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 1.dp.toPx()
                )
            }

            fun drawSeries(values: List<Double>, lineColor: Color) {
                val path = Path()
                val fillPath = Path()
                val coords = values.mapIndexed { idx, v ->
                    val x = padX + idx * stepX
                    val y = 6.dp.toPx() + usableH - ((v / maxVal) * usableH).toFloat()
                    Offset(x, y)
                }
                coords.forEachIndexed { idx, pt ->
                    if (idx == 0) {
                        path.moveTo(pt.x, pt.y)
                        fillPath.moveTo(pt.x, usableH + 6.dp.toPx())
                        fillPath.lineTo(pt.x, pt.y)
                    } else {
                        path.lineTo(pt.x, pt.y)
                        fillPath.lineTo(pt.x, pt.y)
                    }
                }
                fillPath.lineTo(coords.last().x, usableH + 6.dp.toPx())
                fillPath.close()

                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(lineColor.copy(alpha = 0.18f), Color.Transparent)
                    )
                )
                drawPath(
                    path = path,
                    color = lineColor,
                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                )
                coords.forEach { pt ->
                    drawCircle(color = tokens.card, radius = 5.dp.toPx(), center = pt)
                    drawCircle(color = lineColor, radius = 3.5.dp.toPx(), center = pt)
                }
            }

            drawSeries(points.map { it.income }, tokens.positive)
            drawSeries(points.map { it.expense }, tokens.negative)
        }

        Spacer(modifier = Modifier.height(4.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            points.forEach { pt ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = pt.monthLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = CurrencyFormatter.formatCompact(pt.savings, currency),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (pt.savings >= 0) tokens.positive else tokens.negative
                    )
                }
            }
        }
    }
}

@Composable
fun CategoryHorizontalBarList(
    items: List<CategoryBreakdownItem>,
    currency: CurrencyOption,
    modifier: Modifier = Modifier
) {
    val tokens = RupeeFlowThemeTokens.colors
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items.forEachIndexed { idx, item ->
            val color = RupeeFlowChartPalette[idx % RupeeFlowChartPalette.size]
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${item.categoryName} (${item.transactionCount})",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "${CurrencyFormatter.format(item.amount, currency)} • ${item.percentage.roundToInt()}%",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                LinearProgressIndicator(
                    progress = { (item.percentage / 100f).coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(CircleShape),
                    color = color,
                    trackColor = tokens.pill
                )
            }
        }
    }
}

@Composable
private fun ChartLegendDot(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
