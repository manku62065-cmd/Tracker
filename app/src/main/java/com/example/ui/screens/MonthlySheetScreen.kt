package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CheckBoxOutlineBlank
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.GoalRecord
import com.example.data.HabitRecord
import com.example.data.MonthInfo
import com.example.data.TrackerStatsCalculator
import com.example.ui.components.CompletionDonutChart
import com.example.ui.components.DailyCompletionAreaChart
import com.example.ui.components.HourglassBadge
import com.example.ui.theme.LocalTrackerColors

private val StickyHabitColumnWidth = 176.dp
private val DayCellWidth = 48.dp
private val HabitRowHeight = 64.dp

@Composable
fun MonthlySheetScreen(
    month: MonthInfo,
    habits: List<HabitRecord>,
    goals: List<GoalRecord>,
    onToggleHabitDay: (HabitRecord, Int) -> Unit,
    onAddHabit: () -> Unit,
    onEditHabit: (HabitRecord) -> Unit,
    onToggleGoalDone: (GoalRecord) -> Unit,
    onAddGoal: () -> Unit,
    onEditGoal: (GoalRecord) -> Unit,
    onDeleteGoal: (GoalRecord) -> Unit,
    modifier: Modifier = Modifier,
) {
    val stats = remember(month, habits, goals) {
        TrackerStatsCalculator.computeMonthStats(month, habits, goals)
    }

    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Month Hero & Donut Summary Card
        item(key = "hero_${month.key}") {
            MonthHeroCard(month = month, statsDone = stats.done, statsPlanned = stats.planned, statsPct = stats.pct, goalsDone = stats.goalsDone, goalsTotal = stats.goalsTotal)
        }

        // 2. Daily Completion Chart Card
        item(key = "chart_${month.key}") {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                DailyCompletionAreaChart(
                    dailyScores = stats.dailyScores,
                    monthKey = month.key,
                    modifier = Modifier.padding(16.dp)
                )
            }
        }

        // 3. Daily Habits Spreadsheet Matrix Card
        item(key = "habits_${month.key}") {
            HabitsMatrixCard(
                month = month,
                habits = habits,
                onToggleHabitDay = onToggleHabitDay,
                onAddHabit = onAddHabit,
                onEditHabit = onEditHabit,
            )
        }

        // 4. Warm Cream Monthly Goals Card
        item(key = "goals_${month.key}") {
            MonthlyGoalsCard(
                month = month,
                goals = goals,
                onToggleGoalDone = onToggleGoalDone,
                onAddGoal = onAddGoal,
                onEditGoal = onEditGoal,
                onDeleteGoal = onDeleteGoal,
            )
        }
    }
}

@Composable
private fun MonthHeroCard(
    month: MonthInfo,
    statsDone: Int,
    statsPlanned: Int,
    statsPct: Int,
    goalsDone: Int,
    goalsTotal: Int,
) {
    val ext = LocalTrackerColors.current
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
                            text = "2027 SHEET",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.8.sp
                            ),
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = month.name,
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CompactStatPill(
                        label = "Checks",
                        value = "$statsDone/$statsPlanned",
                        modifier = Modifier.weight(1f)
                    )
                    CompactStatPill(
                        label = "Goals",
                        value = "$goalsDone/$goalsTotal",
                        containerColor = ext.goalsCardHeaderBg,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            CompletionDonutChart(
                percentage = statsPct,
                subtitle = "$statsDone of $statsPlanned",
                ringSize = 90.dp,
                strokeWidth = 9.dp
            )
        }
    }
}

@Composable
private fun CompactStatPill(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surfaceVariant,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = containerColor,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = LocalTrackerColors.current.mutedText,
                maxLines = 1
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun HabitsMatrixCard(
    month: MonthInfo,
    habits: List<HabitRecord>,
    onToggleHabitDay: (HabitRecord, Int) -> Unit,
    onAddHabit: () -> Unit,
    onEditHabit: (HabitRecord) -> Unit,
) {
    val ext = LocalTrackerColors.current
    val horizontalScrollState = rememberScrollState()

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Card Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 12.dp, top = 14.dp, bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Daily Habits",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Tap a habit to edit name or target · Scroll days →",
                        style = MaterialTheme.typography.bodySmall,
                        color = ext.mutedText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.width(8.dp))
                FilledTonalButton(
                    onClick = onAddHabit,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    ),
                    modifier = Modifier.testTag("add_habit_button")
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Habit", style = MaterialTheme.typography.labelLarge)
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline)

            if (habits.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CheckBoxOutlineBlank,
                        contentDescription = null,
                        tint = ext.mutedText,
                        modifier = Modifier.size(36.dp)
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "No habits in ${month.name} yet",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Tap \"+ Habit\" to add your first daily habit.",
                        style = MaterialTheme.typography.bodySmall,
                        color = ext.mutedText,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                Row(modifier = Modifier.fillMaxWidth()) {
                    // Sticky Left Column: Habit Name, Progress & Edit Affordance
                    Column(
                        modifier = Modifier
                            .width(StickyHabitColumnWidth)
                            .background(ext.stickyBg)
                    ) {
                        // Header Cell
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                .padding(horizontal = 12.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            Text(
                                text = "HABIT / PROGRESS",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.5.sp
                                ),
                                color = ext.mutedText
                            )
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline)

                        habits.forEachIndexed { index, habit ->
                            val doneCount = habit.completedDaySet.count { it in 1..month.days }
                            val progress = (doneCount.toFloat() / habit.targetInt.toFloat()).coerceIn(0f, 1f)
                            val metTarget = doneCount >= habit.targetInt

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(HabitRowHeight)
                                    .clickable { onEditHabit(habit) }
                                    .padding(start = 12.dp, end = 2.dp)
                                    .testTag("edit_habit_row_$index"),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = habit.name,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    LinearProgressIndicator(
                                        progress = { progress },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(5.dp)
                                            .clip(RoundedCornerShape(4.dp)),
                                        color = if (metTarget) ext.amberAccent else MaterialTheme.colorScheme.primary,
                                        trackColor = MaterialTheme.colorScheme.primaryContainer,
                                        strokeCap = StrokeCap.Round
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = "$doneCount / ${habit.targetInt} days",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                        color = if (metTarget) ext.amberAccent else ext.mutedText
                                    )
                                }
                                IconButton(
                                    onClick = { onEditHabit(habit) },
                                    modifier = Modifier.testTag("edit_habit_button_$index")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Edit,
                                        contentDescription = "Edit ${habit.name}",
                                        tint = ext.mutedText,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            if (index < habits.lastIndex) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))
                            }
                        }
                    }

                    VerticalDivider(
                        thickness = 1.dp,
                        color = MaterialTheme.colorScheme.outline
                    )

                    // Horizontally Scrollable Days Matrix
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .horizontalScroll(horizontalScrollState)
                    ) {
                        // Weekday Letter + Day Number Header Row
                        Row(
                            modifier = Modifier
                                .height(48.dp)
                                .background(MaterialTheme.colorScheme.surfaceVariant),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            for (day in 1..month.days) {
                                val letter = month.weekdayLetterForDay(day)
                                val isWeekend = letter == "S"
                                Column(
                                    modifier = Modifier.width(DayCellWidth),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        text = letter,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Medium
                                        ),
                                        color = if (isWeekend) ext.amberAccent else ext.mutedText
                                    )
                                    Text(
                                        text = "$day",
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline)

                        habits.forEachIndexed { hIdx, habit ->
                            val completedSet = habit.completedDaySet
                            Row(
                                modifier = Modifier.height(HabitRowHeight),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                for (day in 1..month.days) {
                                    val isChecked = completedSet.contains(day)
                                    val bgColor by animateColorAsState(
                                        targetValue = if (isChecked) ext.checkActiveBg else MaterialTheme.colorScheme.surface,
                                        label = "chk_${habit.id}_$day"
                                    )
                                    val borderColor = if (isChecked) ext.checkActiveBg else ext.checkBorder
                                    val isWeekend = month.weekdayLetterForDay(day) == "S"

                                    Box(
                                        modifier = Modifier
                                            .width(DayCellWidth)
                                            .height(HabitRowHeight)
                                            .background(
                                                if (isWeekend) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                                                else Color.Transparent
                                            )
                                            .clickable { onToggleHabitDay(habit, day) }
                                            .testTag("habit_check_${hIdx}_$day"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(26.dp)
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(bgColor)
                                                .border(1.5.dp, borderColor, RoundedCornerShape(6.dp)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (isChecked) {
                                                Icon(
                                                    imageVector = Icons.Outlined.Check,
                                                    contentDescription = "${habit.name} day $day completed",
                                                    tint = ext.checkActiveContent,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            if (hIdx < habits.lastIndex) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MonthlyGoalsCard(
    month: MonthInfo,
    goals: List<GoalRecord>,
    onToggleGoalDone: (GoalRecord) -> Unit,
    onAddGoal: () -> Unit,
    onEditGoal: (GoalRecord) -> Unit,
    onDeleteGoal: (GoalRecord) -> Unit,
) {
    val ext = LocalTrackerColors.current
    val doneCount = goals.count { it.done }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = ext.goalsCardBg,
        border = BorderStroke(1.dp, ext.goalsCardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(ext.goalsCardHeaderBg)
                    .padding(start = 16.dp, end = 12.dp, top = 12.dp, bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(
                        imageVector = Icons.Outlined.Flag,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "${month.name} Goals",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "$doneCount of ${goals.size} completed · Tap text to edit",
                            style = MaterialTheme.typography.bodySmall,
                            color = ext.mutedText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
                FilledTonalButton(
                    onClick = onAddGoal,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier.testTag("add_goal_button")
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Goal", style = MaterialTheme.typography.labelLarge)
                }
            }

            HorizontalDivider(color = ext.goalsCardBorder)

            if (goals.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Flag,
                        contentDescription = null,
                        tint = ext.mutedText,
                        modifier = Modifier.size(32.dp)
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "No monthly goals set for ${month.name}",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Tap \"+ Goal\" to set a milestone for this month.",
                        style = MaterialTheme.typography.bodySmall,
                        color = ext.mutedText,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                Column(modifier = Modifier.fillMaxWidth()) {
                    goals.forEachIndexed { index, goal ->
                        val boxBg by animateColorAsState(
                            targetValue = if (goal.done) ext.checkActiveBg else MaterialTheme.colorScheme.surface,
                            label = "goal_chk_${goal.id}"
                        )
                        val boxBorder = if (goal.done) ext.checkActiveBg else ext.goalCheckBorder

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 4.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // 48.dp touch target for Goal Checkbox
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clickable { onToggleGoalDone(goal) }
                                    .testTag("goal_check_$index"),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(22.dp)
                                        .clip(RoundedCornerShape(5.dp))
                                        .background(boxBg)
                                        .border(1.5.dp, boxBorder, RoundedCornerShape(5.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (goal.done) {
                                        Icon(
                                            imageVector = Icons.Outlined.Check,
                                            contentDescription = "Completed",
                                            tint = ext.checkActiveContent,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                            }

                            Text(
                                text = goal.text,
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontWeight = FontWeight.Medium,
                                    textDecoration = if (goal.done) TextDecoration.LineThrough else TextDecoration.None
                                ),
                                color = if (goal.done) ext.mutedText else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { onEditGoal(goal) }
                                    .padding(vertical = 12.dp, horizontal = 4.dp)
                                    .testTag("goal_text_$index")
                            )

                            IconButton(
                                onClick = { onEditGoal(goal) },
                                modifier = Modifier.testTag("edit_goal_button_$index")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Edit,
                                    contentDescription = "Edit goal ${goal.text}",
                                    tint = ext.mutedText,
                                    modifier = Modifier.size(18.dp)
                                )
                            }

                            IconButton(
                                onClick = { onDeleteGoal(goal) },
                                modifier = Modifier.testTag("delete_goal_inline_button_$index")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.DeleteOutline,
                                    contentDescription = "Delete goal ${goal.text}",
                                    tint = ext.mutedText,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        if (index < goals.lastIndex) {
                            HorizontalDivider(
                                color = ext.goalsCardBorder.copy(alpha = 0.7f),
                                modifier = Modifier.padding(horizontal = 14.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
