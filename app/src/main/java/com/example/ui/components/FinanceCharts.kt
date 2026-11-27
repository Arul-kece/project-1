package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.BudgetAllocationEntity
import com.example.ui.theme.LocalExtendedColors
import com.example.ui.viewmodel.MonthlyTrendPoint

@Composable
fun AllocationDonutChart(
    allocations: List<BudgetAllocationEntity>,
    totalPercent: Int,
    modifier: Modifier = Modifier
) {
    val ext = LocalExtendedColors.current
    val segmentColors = listOf(
        ext.chartSegment1,
        ext.chartSegment2,
        ext.chartSegment3,
        ext.chartSegment4
    )

    val animatedFraction by animateFloatAsState(
        targetValue = (totalPercent.coerceIn(0, 100)) / 100f,
        animationSpec = tween(durationMillis = 500),
        label = "donut_fraction"
    )

    Box(
        modifier = modifier.size(144.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = 16.dp.toPx()
            val inset = strokePx / 2f
            val arcSize = Size(size.width - strokePx, size.height - strokePx)
            val topLeft = Offset(inset, inset)

            // Track ring
            drawArc(
                color = ext.chartTrack,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )

            if (totalPercent > 0) {
                var currentAngle = -90f
                val totalSweepAvailable = 360f * animatedFraction
                allocations.forEachIndexed { idx, bucket ->
                    if (bucket.percentage > 0) {
                        val sweep = (bucket.percentage.toFloat() / totalPercent.coerceAtLeast(100)) * 360f *
                            (if (totalPercent <= 100) (animatedFraction / (totalPercent / 100f).coerceAtLeast(0.01f)) else 1f)
                        val clampedSweep = sweep.coerceAtMost(360f - (currentAngle + 90f)).coerceAtLeast(0f)
                        if (clampedSweep > 0.5f) {
                            drawArc(
                                color = segmentColors[idx % segmentColors.size],
                                startAngle = currentAngle,
                                sweepAngle = clampedSweep,
                                useCenter = false,
                                topLeft = topLeft,
                                size = arcSize,
                                style = Stroke(width = strokePx, cap = StrokeCap.Butt)
                            )
                            currentAngle += clampedSweep
                        }
                    }
                }
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "Total Anggaran",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Text(
                text = "$totalPercent%",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
fun IncomeExpenseBarChart(
    points: List<MonthlyTrendPoint>,
    modifier: Modifier = Modifier
) {
    val ext = LocalExtendedColors.current
    val primaryColor = MaterialTheme.colorScheme.primary
    val containerColor = MaterialTheme.colorScheme.primaryContainer
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant

    val maxValue = points.maxOfOrNull { maxOf(it.income, it.expense) }?.coerceAtLeast(1L) ?: 1L
    val hasAnyValue = points.any { it.income > 0L || it.expense > 0L }

    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(152.dp)
        ) {
            val topPad = 14.dp.toPx()
            val bottomPad = 8.dp.toPx()
            val chartHeight = (size.height - topPad - bottomPad).coerceAtLeast(1f)
            val dashEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)

            // 4 horizontal gridlines matching screen mockup
            for (i in 0..3) {
                val y = topPad + (chartHeight / 3f) * i
                drawLine(
                    color = ext.chartGrid,
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 1.dp.toPx(),
                    pathEffect = if (i < 3) dashEffect else null
                )
            }

            if (points.isNotEmpty()) {
                val groupWidth = size.width / points.size
                val barWidth = (groupWidth * 0.30f).coerceAtMost(18.dp.toPx())
                val barGap = 4.dp.toPx()
                val baselineY = topPad + chartHeight

                points.forEachIndexed { idx, pt ->
                    val centerX = groupWidth * idx + groupWidth / 2f
                    val incomeRatio = if (hasAnyValue) (pt.income.toFloat() / maxValue.toFloat()).coerceIn(0f, 1f) else 0f
                    val expenseRatio = if (hasAnyValue) (pt.expense.toFloat() / maxValue.toFloat()).coerceIn(0f, 1f) else 0f

                    val incHeight = chartHeight * incomeRatio
                    val expHeight = chartHeight * expenseRatio

                    if (incHeight > 1f) {
                        drawRoundRect(
                            color = if (pt.isCurrentMonth) primaryColor else containerColor,
                            topLeft = Offset(centerX - barWidth - barGap / 2f, baselineY - incHeight),
                            size = Size(barWidth, incHeight),
                            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                        )
                    }
                    if (expHeight > 1f) {
                        drawRoundRect(
                            color = if (pt.isCurrentMonth) ext.chartSegment3 else ext.chartSegment4,
                            topLeft = Offset(centerX + barGap / 2f, baselineY - expHeight),
                            size = Size(barWidth, expHeight),
                            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceAround
        ) {
            points.forEach { pt ->
                Text(
                    text = pt.monthLabel,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = if (pt.isCurrentMonth) FontWeight.ExtraBold else FontWeight.SemiBold
                    ),
                    color = if (pt.isCurrentMonth) primaryColor else labelColor
                )
            }
        }
    }
}

@Composable
fun TargetAccumulationChart(
    collectedAmount: Long,
    targetAmount: Long,
    monthLabels: List<String>,
    modifier: Modifier = Modifier
) {
    val ext = LocalExtendedColors.current
    val primaryColor = MaterialTheme.colorScheme.primary
    val containerColor = MaterialTheme.colorScheme.primaryContainer
    val surfaceLowest = MaterialTheme.colorScheme.surfaceContainerLowest

    val progressFraction by animateFloatAsState(
        targetValue = if (targetAmount > 0L) (collectedAmount.toFloat() / targetAmount.toFloat()).coerceIn(0f, 1f) else 0f,
        animationSpec = tween(durationMillis = 550),
        label = "target_line_progress"
    )

    val labels = if (monthLabels.size == 6) monthLabels else listOf("Jan", "Feb", "Mar", "Apr", "Mei", "Jun")

    Column(modifier = modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(132.dp)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val leftPad = 14.dp.toPx()
                val rightPad = 14.dp.toPx()
                val topPad = 24.dp.toPx()
                val bottomPad = 14.dp.toPx()
                val chartW = (size.width - leftPad - rightPad).coerceAtLeast(1f)
                val chartH = (size.height - topPad - bottomPad).coerceAtLeast(1f)
                val baseY = topPad + chartH

                val dashEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)

                // Target line at top
                drawLine(
                    color = ext.chartSegment3,
                    start = Offset(leftPad, topPad),
                    end = Offset(size.width - rightPad, topPad),
                    strokeWidth = 1.5.dp.toPx(),
                    pathEffect = dashEffect
                )

                // Mid & bottom grid lines
                drawLine(
                    color = ext.chartGrid,
                    start = Offset(leftPad, topPad + chartH * 0.38f),
                    end = Offset(size.width - rightPad, topPad + chartH * 0.38f),
                    strokeWidth = 1.dp.toPx()
                )
                drawLine(
                    color = ext.chartGrid,
                    start = Offset(leftPad, topPad + chartH * 0.72f),
                    end = Offset(size.width - rightPad, topPad + chartH * 0.72f),
                    strokeWidth = 1.dp.toPx()
                )
                drawLine(
                    color = ext.cardBorder,
                    start = Offset(leftPad, baseY),
                    end = Offset(size.width - rightPad, baseY),
                    strokeWidth = 1.dp.toPx()
                )

                // Build smooth curve points (flat at 0 when collectedAmount == 0)
                val stepX = chartW / 5f
                val nodePoints = (0..5).map { idx ->
                    val x = leftPad + stepX * idx
                    val ramp = when (idx) {
                        0 -> 0.15f
                        1 -> 0.32f
                        2 -> 0.52f
                        3 -> 0.75f
                        4 -> 1.0f
                        else -> 1.0f
                    }
                    val y = if (progressFraction <= 0.001f) {
                        baseY
                    } else if (idx < 5) {
                        baseY - (chartH * progressFraction * ramp)
                    } else {
                        baseY - (chartH * (progressFraction * 1.05f).coerceAtMost(1f))
                    }
                    Offset(x, y)
                }

                // Area fill up to current month (index 4)
                val areaPath = Path().apply {
                    moveTo(nodePoints[0].x, baseY)
                    for (i in 0..4) {
                        lineTo(nodePoints[i].x, nodePoints[i].y)
                    }
                    lineTo(nodePoints[4].x, baseY)
                    close()
                }
                drawPath(
                    path = areaPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(containerColor.copy(alpha = 0.32f), Color.Transparent),
                        startY = topPad,
                        endY = baseY
                    )
                )

                // Main stroke path
                val linePath = Path().apply {
                    moveTo(nodePoints[0].x, nodePoints[0].y)
                    for (i in 1..4) {
                        lineTo(nodePoints[i].x, nodePoints[i].y)
                    }
                }
                drawPath(
                    path = linePath,
                    color = containerColor,
                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )

                // Dotted projection to next month
                drawLine(
                    color = ext.chartSegment3,
                    start = nodePoints[4],
                    end = nodePoints[5],
                    strokeWidth = 2.dp.toPx(),
                    pathEffect = dashEffect
                )

                // Draw milestone nodes
                nodePoints.forEachIndexed { idx, pt ->
                    if (idx == 4) {
                        // Highlighted active node
                        drawCircle(color = ext.badgeBg, radius = 8.dp.toPx(), center = pt)
                        drawCircle(color = primaryColor, radius = 5.dp.toPx(), center = pt)
                        drawCircle(
                            color = surfaceLowest,
                            radius = 5.dp.toPx(),
                            center = pt,
                            style = Stroke(width = 2.dp.toPx())
                        )
                    } else {
                        drawCircle(color = surfaceLowest, radius = 3.5.dp.toPx(), center = pt)
                        drawCircle(
                            color = if (idx == 5) ext.chartSegment3 else containerColor,
                            radius = 3.5.dp.toPx(),
                            center = pt,
                            style = Stroke(width = 2.dp.toPx())
                        )
                    }
                }
            }

            // Target label at top-right
            Text(
                text = if (targetAmount > 0L) "Target ${formatCompactRupiah(targetAmount)}" else "Target Rp 0",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                color = primaryColor,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(end = 8.dp, top = 2.dp)
            )

            // Current value floating tooltip pill
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 36.dp, bottom = 26.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(ext.tooltipBg)
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Text(
                    text = formatCompactRupiah(collectedAmount),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                    color = ext.tooltipText
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            labels.forEachIndexed { idx, lbl ->
                val isCurrent = idx == 4
                Text(
                    text = if (idx == 5) "$lbl*" else lbl,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.sp,
                        fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium
                    ),
                    color = if (isCurrent) primaryColor else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
