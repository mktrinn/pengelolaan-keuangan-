package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.CategoryBreakdown
import com.example.model.CurrencyCode
import com.example.model.MonthlyChartPoint
import com.example.ui.theme.ExpenseRose
import com.example.ui.theme.IncomeEmerald
import com.example.ui.theme.MoneyTextMedium
import com.example.ui.theme.MoneyTextSmall
import com.example.util.CurrencyFormatter
import kotlin.math.max

@Composable
fun MonthlyBarChart(
    points: List<MonthlyChartPoint>,
    currency: CurrencyCode,
    modifier: Modifier = Modifier
) {
    var selectedIndex by remember(points) {
        mutableIntStateOf(points.lastIndex.coerceAtLeast(0))
    }
    var animationTriggered by remember { mutableStateOf(false) }
    LaunchedEffect(points) { animationTriggered = true }
    val progress by animateFloatAsState(
        targetValue = if (animationTriggered) 1f else 0f,
        animationSpec = tween(durationMillis = 550),
        label = "barChartProgress"
    )

    val maxVal = remember(points) {
        max(1.0, points.maxOfOrNull { max(it.income, it.expense) } ?: 1.0)
    }

    val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
    val selectedBg = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
    val incomeColor = IncomeEmerald
    val expenseColor = ExpenseRose

    Column(modifier = modifier.fillMaxWidth()) {
        val selected = points.getOrNull(selectedIndex)
        if (selected != null) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${selected.label} ${selected.year}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        Text(
                            text = "+${CurrencyFormatter.formatCompact(selected.income, currency)}",
                            style = MoneyTextSmall,
                            color = incomeColor
                        )
                        Text(
                            text = "-${CurrencyFormatter.formatCompact(selected.expense, currency)}",
                            style = MoneyTextSmall,
                            color = expenseColor
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
        }

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(190.dp)
                .pointerInput(points) {
                    detectTapGestures { tapOffset ->
                        if (points.isEmpty()) return@detectTapGestures
                        val groupWidth = size.width.toFloat() / points.size
                        val idx = (tapOffset.x / groupWidth).toInt().coerceIn(0, points.lastIndex)
                        selectedIndex = idx
                    }
                }
        ) {
            if (points.isEmpty()) return@Canvas
            val chartHeight = size.height
            val groupWidth = size.width / points.size
            val barWidth = (groupWidth * 0.28f).coerceIn(8.dp.toPx(), 20.dp.toPx())
            val gap = 4.dp.toPx()

            // Horizontal dashed guide lines
            val dashEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
            listOf(0.25f, 0.5f, 0.75f, 1f).forEach { ratio ->
                val y = chartHeight * (1f - ratio)
                drawLine(
                    color = gridColor,
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 1.dp.toPx(),
                    pathEffect = dashEffect
                )
            }

            points.forEachIndexed { idx, pt ->
                val centerX = groupWidth * idx + groupWidth / 2f
                if (idx == selectedIndex) {
                    drawRoundRect(
                        color = selectedBg,
                        topLeft = Offset(groupWidth * idx + 4.dp.toPx(), 0f),
                        size = Size(groupWidth - 8.dp.toPx(), chartHeight),
                        cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx())
                    )
                }

                val incHeight = ((pt.income / maxVal).toFloat() * chartHeight * 0.92f * progress)
                    .coerceAtLeast(if (pt.income > 0) 4.dp.toPx() else 0f)
                val expHeight = ((pt.expense / maxVal).toFloat() * chartHeight * 0.92f * progress)
                    .coerceAtLeast(if (pt.expense > 0) 4.dp.toPx() else 0f)

                if (incHeight > 0f) {
                    drawRoundRect(
                        color = incomeColor,
                        topLeft = Offset(centerX - gap / 2f - barWidth, chartHeight - incHeight),
                        size = Size(barWidth, incHeight),
                        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                    )
                }
                if (expHeight > 0f) {
                    drawRoundRect(
                        color = expenseColor,
                        topLeft = Offset(centerX + gap / 2f, chartHeight - expHeight),
                        size = Size(barWidth, expHeight),
                        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceAround
        ) {
            points.forEachIndexed { idx, pt ->
                Text(
                    text = pt.label,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (idx == selectedIndex) FontWeight.Bold else FontWeight.Normal,
                    color = if (idx == selectedIndex) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            LegendDot(color = incomeColor, label = "Pemasukan")
            Spacer(modifier = Modifier.size(18.dp))
            LegendDot(color = expenseColor, label = "Pengeluaran")
        }
    }
}

@Composable
fun CategoryDonutChart(
    breakdowns: List<CategoryBreakdown>,
    totalExpense: Double,
    currency: CurrencyCode,
    modifier: Modifier = Modifier
) {
    var animated by remember { mutableStateOf(false) }
    LaunchedEffect(breakdowns) { animated = true }
    val sweepScale by animateFloatAsState(
        targetValue = if (animated) 1f else 0f,
        animationSpec = tween(durationMillis = 600),
        label = "donutSweep"
    )
    val emptyRingColor = MaterialTheme.colorScheme.surfaceVariant

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(190.dp)) {
            val strokeWidth = 26.dp.toPx()
            val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
            val topLeft = Offset(strokeWidth / 2f, strokeWidth / 2f)

            if (breakdowns.isEmpty() || totalExpense <= 0.0) {
                drawArc(
                    color = emptyRingColor,
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth)
                )
                return@Canvas
            }

            var startAngle = -90f
            breakdowns.forEach { item ->
                val rawSweep = (item.percentage * 360f) * sweepScale
                val gap = if (breakdowns.size > 1 && rawSweep > 6f) 3f else 0f
                drawArc(
                    color = Color(item.colorHex),
                    startAngle = startAngle + gap / 2f,
                    sweepAngle = (rawSweep - gap).coerceAtLeast(1f),
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
                )
                startAngle += rawSweep
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "Total Keluar",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = CurrencyFormatter.formatCompact(totalExpense, currency),
                style = MoneyTextMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Surface(
            color = color,
            shape = CircleShape,
            modifier = Modifier.size(10.dp)
        ) {}
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
