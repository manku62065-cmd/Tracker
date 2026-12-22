package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AchievementCalculator
import com.example.data.GoalRecord
import com.example.data.HabitRecord
import com.example.data.TrackerStatsCalculator
import com.example.ui.components.CompletionDonutChart
import com.example.ui.components.HourglassBadge
import com.example.ui.components.MonthlyBarChart
import com.example.ui.theme.LocalTrackerColors

@Composable
fun AnnualOverviewScreen(
    habitsByMonth: Map<String, List<HabitRecord>>,
    goalsByMonth: Map<String, List<GoalRecord>>,
    onSelectMonth: (String) -> Unit,
    onOpenAwards: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val annual = remember(habitsByMonth, goalsByMonth) {
        TrackerStatsCalculator.computeAnnualStats(habitsByMonth, goalsByMonth)
    }
    val awardSummary = remember(habitsByMonth, goalsByMonth) {
        AchievementCalculator.compute(habitsByMonth, goalsByMonth)
    }
    val ext = LocalTrackerColors.current

    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Annual Hero Card
        item(key = "annual_hero") {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            HourglassBadge(size = 44.dp)
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "YEAR IN REVIEW",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 0.8.sp
                                    ),
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "2027 Overview",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = "Tap any bar or month row below to jump right into that sheet.",
                            style = MaterialTheme.typography.bodySmall,
                            color = ext.mutedText
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    CompletionDonutChart(
                        percentage = annual.overallPct,
                        subtitle = "Overall",
                        ringSize = 90.dp,
                        strokeWidth = 9.dp
                    )
                }
            }
        }

        // 2x2 Summary KPI Grid
        item(key = "annual_kpis") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    KpiCard(
                        icon = Icons.Outlined.TrendingUp,
                        label = "Overall Progress",
                        value = "${annual.overallPct}%",
                        subtitle = "${annual.totalDone} / ${annual.totalPlanned} checks",
                        modifier = Modifier.weight(1f)
                    )
                    KpiCard(
                        icon = Icons.Outlined.TaskAlt,
                        label = "Habits Completed",
                        value = "${annual.totalDone}",
                        subtitle = "Across all 12 months",
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    KpiCard(
                        icon = Icons.Outlined.Flag,
                        label = "Goals Achieved",
                        value = "${annual.totalGoalsDone}/${annual.totalGoals}",
                        subtitle = "Monthly milestones",
                        containerColor = ext.goalsCardBg,
                        borderColor = ext.goalsCardBorder,
                        modifier = Modifier.weight(1f)
                    )
                    KpiCard(
                        icon = Icons.Outlined.EmojiEvents,
                        label = "Best Month",
                        value = annual.bestMonthName,
                        subtitle = if (annual.bestMonthKey != null) "Top consistency" else "No checks yet",
                        containerColor = ext.amberSoft,
                        borderColor = ext.amberAccent.copy(alpha = 0.45f),
                        iconTint = ext.amberAccent,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Achievements Quick Card
        item(key = "annual_awards_card") {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = ext.goalsCardBg,
                border = BorderStroke(1.dp, ext.amberAccent.copy(alpha = 0.55f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenAwards)
                    .testTag("overview_awards_card")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.EmojiEvents,
                        contentDescription = null,
                        tint = ext.amberAccent,
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Day, Week & Month Achievements",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${awardSummary.unlockedCount}/${awardSummary.totalCount} unlocked · Best streak: ${awardSummary.longestStreak} days",
                            style = MaterialTheme.typography.bodySmall,
                            color = ext.mutedText
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                        contentDescription = "Open achievements",
                        tint = ext.amberAccent,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }

        // Monthly Bar Chart Card
        item(key = "annual_bar_chart") {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                MonthlyBarChart(
                    rows = annual.rows,
                    bestMonthKey = annual.bestMonthKey,
                    onSelectMonth = onSelectMonth,
                    modifier = Modifier.padding(16.dp)
                )
            }
        }

        // Breakdown List Header
        item(key = "breakdown_header") {
            Text(
                text = "12-Month Breakdown",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(start = 4.dp, top = 4.dp)
            )
        }

        // Month Rows
        items(annual.rows, key = { it.month.key }) { row ->
            val isBest = annual.bestMonthKey != null && row.month.key == annual.bestMonthKey && row.done > 0
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(
                    1.dp,
                    if (isBest) ext.amberAccent.copy(alpha = 0.65f) else MaterialTheme.colorScheme.outline
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSelectMonth(row.month.key) }
                    .testTag("annual_month_row_${row.month.key.lowercase()}")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = row.month.name,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (isBest) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = ext.amberSoft
                                ) {
                                    Text(
                                        text = "Best",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = ext.amberAccent,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        LinearProgressIndicator(
                            progress = { (row.pct / 100f).coerceIn(0f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(4.dp)),
                            color = if (isBest) ext.amberAccent else MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.primaryContainer,
                            strokeCap = StrokeCap.Round
                        )
                        Spacer(Modifier.height(5.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "${row.done}/${row.planned} checks",
                                style = MaterialTheme.typography.bodySmall,
                                color = ext.mutedText
                            )
                            Text(
                                text = "Goals: ${row.goalsDone}/${row.goalsTotal}",
                                style = MaterialTheme.typography.bodySmall,
                                color = ext.mutedText
                            )
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = "${row.pct}%",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = if (isBest) ext.amberAccent else MaterialTheme.colorScheme.primary
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                        contentDescription = "Open ${row.month.name}",
                        tint = ext.mutedText,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
        item {
            HorizontalDivider(color = Color.Transparent, modifier = Modifier.height(6.dp))
        }
    }
}

@Composable
private fun KpiCard(
    icon: ImageVector,
    label: String,
    value: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    borderColor: Color = MaterialTheme.colorScheme.outline,
    iconTint: Color = MaterialTheme.colorScheme.primary,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = LocalTrackerColors.current.mutedText,
                    maxLines = 1
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = LocalTrackerColors.current.mutedText,
                maxLines = 1
            )
        }
    }
}
