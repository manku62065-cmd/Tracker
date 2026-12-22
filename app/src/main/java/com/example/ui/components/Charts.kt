package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.HourglassEmpty
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.MonthStats
import com.example.ui.theme.LocalTrackerColors
import com.example.ui.theme.Sage200
import kotlin.math.roundToInt

@Composable
fun HourglassBadge(modifier: Modifier = Modifier, size: Dp = 48.dp) {
    Surface(
        modifier = modifier.size(size),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.primary,
        shadowElevation = 2.dp
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = Icons.Outlined.HourglassEmpty,
                contentDescription = "2027 Habit Tracker",
                tint = Sage200,
                modifier = Modifier.size(size * 0.52f)
            )
        }
    }
}

@Composable
fun CompletionDonutChart(
    percentage: Int,
    subtitle: String,
    modifier: Modifier = Modifier,
    ringSize: Dp = 92.dp,
    strokeWidth: Dp = 10.dp,
) {
    val animatedPct by animateFloatAsState(
        targetValue = percentage.coerceIn(0, 100).toFloat(),
        animationSpec = spring(dampingRatio = 0.85f, stiffness = 260f),
        label = "donut_progress"
    )
    val trackColor = MaterialTheme.colorScheme.primaryContainer
    val activeColor = MaterialTheme.colorScheme.primary
    val accentColor = LocalTrackerColors.current.amberAccent

    Box(
        modifier = modifier.size(ringSize),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = strokeWidth.toPx()
            val inset = strokePx / 2f
            val arcSize = Size(this.size.width - strokePx, this.size.height - strokePx)
            drawArc(
                color = trackColor,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
            if (animatedPct > 0f) {
                val sweep = (animatedPct / 100f) * 360f
                drawArc(
                    color = if (animatedPct >= 80f) accentColor else activeColor,
                    startAngle = -90f,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "${animatedPct.roundToInt()}%",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall.copy(
                    color = LocalTrackerColors.current.mutedText,
                    fontSize = 10.sp
                )
            )
        }
    }
}

@Composable
fun DailyCompletionAreaChart(
    dailyScores: List<Int>,
    monthKey: String,
    modifier: Modifier = Modifier,
) {
    var selectedDayIndex by remember(monthKey, dailyScores.size) { mutableStateOf<Int?>(null) }
    val primaryColor = MaterialTheme.colorScheme.primary
    val sageFill = MaterialTheme.colorScheme.primaryContainer
    val gridColor = MaterialTheme.colorScheme.outline
    val amberAccent = LocalTrackerColors.current.amberAccent
    val mutedText = LocalTrackerColors.current.mutedText

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Daily Completion Trend",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )
            val selIdx = selectedDayIndex
            if (selIdx != null && selIdx in dailyScores.indices) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = "$monthKey ${selIdx + 1}: ${dailyScores[selIdx]}%",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            fontWeight = FontWeight.Bold
                        ),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            } else {
                Text(
                    text = "Tap graph to inspect day",
                    style = MaterialTheme.typography.bodySmall,
                    color = mutedText
                )
            }
        }
        Spacer(Modifier.height(10.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(136.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                .padding(horizontal = 10.dp, vertical = 12.dp)
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(dailyScores.size) {
                        detectTapGestures { offset ->
                            if (dailyScores.isEmpty()) return@detectTapGestures
                            val step = if (dailyScores.size > 1) size.width / (dailyScores.size - 1).toFloat() else size.width.toFloat()
                            val idx = (offset.x / step).roundToInt().coerceIn(0, dailyScores.lastIndex)
                            selectedDayIndex = if (selectedDayIndex == idx) null else idx
                        }
                    }
            ) {
                val w = size.width
                val h = size.height
                val topPad = 6.dp.toPx()
                val bottomPad = 6.dp.toPx()
                val chartH = h - topPad - bottomPad

                // Subtle horizontal gridlines (0%, 50%, 100%)
                listOf(0f, 0.5f, 1f).forEach { frac ->
                    val y = topPad + chartH * (1f - frac)
                    drawLine(
                        color = gridColor.copy(alpha = 0.7f),
                        start = Offset(0f, y),
                        end = Offset(w, y),
                        strokeWidth = 1.dp.toPx()
                    )
                }

                if (dailyScores.isEmpty()) return@Canvas

                val stepX = if (dailyScores.size > 1) w / (dailyScores.size - 1).toFloat() else 0f
                val points = dailyScores.mapIndexed { idx, score ->
                    val x = idx * stepX
                    val y = topPad + chartH * (1f - (score.coerceIn(0, 100) / 100f))
                    Offset(x, y)
                }

                val linePath = Path().apply {
                    moveTo(points.first().x, points.first().y)
                    for (i in 1 until points.size) {
                        val prev = points[i - 1]
                        val curr = points[i]
                        val midX = (prev.x + curr.x) / 2f
                        cubicTo(midX, prev.y, midX, curr.y, curr.x, curr.y)
                    }
                }

                val fillPath = Path().apply {
                    addPath(linePath)
                    lineTo(points.last().x, topPad + chartH)
                    lineTo(points.first().x, topPad + chartH)
                    close()
                }

                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(primaryColor.copy(alpha = 0.24f), sageFill.copy(alpha = 0.02f)),
                        startY = topPad,
                        endY = topPad + chartH
                    )
                )

                drawPath(
                    path = linePath,
                    color = primaryColor,
                    style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round)
                )

                selectedDayIndex?.let { sel ->
                    if (sel in points.indices) {
                        val pt = points[sel]
                        drawLine(
                            color = amberAccent.copy(alpha = 0.8f),
                            start = Offset(pt.x, topPad),
                            end = Offset(pt.x, topPad + chartH),
                            strokeWidth = 1.5.dp.toPx()
                        )
                        drawCircle(
                            color = Color.White,
                            radius = 6.dp.toPx(),
                            center = pt
                        )
                        drawCircle(
                            color = amberAccent,
                            radius = 4.dp.toPx(),
                            center = pt
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(4.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("1", style = MaterialTheme.typography.labelSmall, color = mutedText)
            Text(
                text = "${(dailyScores.size / 2).coerceAtLeast(1)}",
                style = MaterialTheme.typography.labelSmall,
                color = mutedText
            )
            Text("${dailyScores.size}", style = MaterialTheme.typography.labelSmall, color = mutedText)
        }
    }
}

@Composable
fun MonthlyBarChart(
    rows: List<MonthStats>,
    bestMonthKey: String?,
    onSelectMonth: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val trackColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
    val amberAccent = LocalTrackerColors.current.amberAccent
    val mutedText = LocalTrackerColors.current.mutedText

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Monthly Completion (Jan–Dec)",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )
            if (bestMonthKey != null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(amberAccent)
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = "Best",
                        style = MaterialTheme.typography.labelSmall,
                        color = mutedText
                    )
                }
            }
        }
        Spacer(Modifier.height(14.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(168.dp),
            horizontalArrangement = Arrangement.spacedBy(3.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            rows.forEach { stats ->
                val isBest = bestMonthKey != null && stats.month.key == bestMonthKey && stats.done > 0
                val barColor = if (isBest) amberAccent else primaryColor
                val animFraction by animateFloatAsState(
                    targetValue = (stats.pct.coerceIn(0, 100) / 100f),
                    animationSpec = spring(dampingRatio = 0.85f, stiffness = 240f),
                    label = "bar_${stats.month.key}"
                )

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(6.dp))
                        .clickable { onSelectMonth(stats.month.key) }
                        .padding(vertical = 2.dp)
                        .testTag("annual_bar_${stats.month.key.lowercase()}"),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Bottom
                ) {
                    Text(
                        text = "${stats.pct}",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 9.sp,
                            fontWeight = if (isBest) FontWeight.Bold else FontWeight.Medium
                        ),
                        color = if (isBest) amberAccent else mutedText,
                        maxLines = 1
                    )
                    Spacer(Modifier.height(4.dp))
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(0.72f)
                            .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp, bottomStart = 3.dp, bottomEnd = 3.dp))
                            .background(trackColor),
                        contentAlignment = Alignment.BottomCenter
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val barH = size.height * animFraction.coerceAtLeast(if (stats.done > 0) 0.04f else 0f)
                            if (barH > 0f) {
                                drawRoundRect(
                                    color = barColor,
                                    topLeft = Offset(0f, size.height - barH),
                                    size = Size(size.width, barH),
                                    cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = stats.month.key.take(1),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = if (isBest) FontWeight.ExtraBold else FontWeight.SemiBold,
                            fontSize = 10.sp
                        ),
                        color = if (isBest) MaterialTheme.colorScheme.onSurface else mutedText,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}
