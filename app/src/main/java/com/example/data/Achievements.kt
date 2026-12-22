package com.example.data

import androidx.compose.runtime.Immutable
import kotlin.math.min
import kotlin.math.roundToInt

enum class AchievementScope(val label: String) {
    DAY("Day"),
    WEEK("Week"),
    MONTH("Month"),
}

enum class AchievementIcon {
    CHECK,
    SPARK,
    STAR,
    BOLT,
    FLAME,
    CALENDAR_WEEK,
    FLAG,
    TARGET,
    MEDAL,
    CROWN,
    SWEEP,
    TROPHY,
}

@Immutable
data class Achievement(
    val id: String,
    val scope: AchievementScope,
    val title: String,
    val description: String,
    val icon: AchievementIcon,
    val current: Int,
    val target: Int,
    val unit: String = "",
    val unlocked: Boolean = current >= target,
) {
    val progressFraction: Float
        get() = if (target > 0) (current.toFloat() / target.toFloat()).coerceIn(0f, 1f) else 0f

    val progressLabel: String
        get() = if (unlocked) {
            "Unlocked"
        } else {
            val suffix = if (unit.isNotEmpty()) " $unit" else ""
            "${min(current, target)} / $target$suffix"
        }
}

@Immutable
data class AchievementSummary(
    val achievements: List<Achievement>,
    val unlockedCount: Int,
    val totalCount: Int,
    val longestStreak: Int,
    val perfectDays: Int,
    val bestWeekPct: Int,
    val strongMonths: Int,
) {
    val unlockedPct: Int
        get() = if (totalCount > 0) ((unlockedCount.toFloat() / totalCount.toFloat()) * 100f).roundToInt() else 0

    fun byScope(scope: AchievementScope): List<Achievement> = achievements.filter { it.scope == scope }
}

object AchievementCalculator {

    /**
     * Computes all Day, Week, and Month achievements strictly from real 2027 habit & goal data.
     */
    fun compute(
        habitsByMonth: Map<String, List<HabitRecord>>,
        goalsByMonth: Map<String, List<GoalRecord>>,
    ): AchievementSummary {
        var totalChecks = 0
        var bestDayPct = 0
        var perfectDays = 0
        var targetsHit = 0
        var totalGoalsDone = 0
        var perfectGoalMonths = 0
        var bestMonthPct = 0
        var strongMonths = 0

        // Flatten all 365 days of 2027 in chronological order for accurate cross-month streaks and weeks
        data class DayRecord(
            val dayOfYear: Int,
            val dayOfWeek: Int, // 0 = Sun, 1 = Mon, ..., 6 = Sat
            val completedCount: Int,
            val habitCount: Int,
            val pct: Int,
        )

        val yearDays = ArrayList<DayRecord>(365)
        var dayIndex = 0

        Calendar2027.MONTHS.forEach { month ->
            val habits = habitsByMonth[month.key].orEmpty()
            val goals = goalsByMonth[month.key].orEmpty()
            val monthStats = TrackerStatsCalculator.computeMonthStats(month, habits, goals)

            totalChecks += monthStats.done
            totalGoalsDone += monthStats.goalsDone
            if (monthStats.pct > bestMonthPct) bestMonthPct = monthStats.pct
            if (monthStats.pct >= 75 && monthStats.done > 0) strongMonths += 1
            if (goals.isNotEmpty() && monthStats.goalsDone == goals.size) perfectGoalMonths += 1

            habits.forEach { habit ->
                val doneInMonth = habit.completedDaySet.count { it in 1..month.days }
                if (habit.targetInt > 0 && doneInMonth >= habit.targetInt) {
                    targetsHit += 1
                }
            }

            for (day in 1..month.days) {
                val completedCount = habits.count { it.isCompletedOn(day) }
                val pct = if (habits.isNotEmpty()) {
                    ((completedCount.toFloat() / habits.size.toFloat()) * 100f).roundToInt()
                } else 0
                if (pct > bestDayPct) bestDayPct = pct
                if (habits.isNotEmpty() && completedCount == habits.size) perfectDays += 1

                val dow = (month.startDay + (day - 1)) % 7
                yearDays.add(
                    DayRecord(
                        dayOfYear = dayIndex,
                        dayOfWeek = dow,
                        completedCount = completedCount,
                        habitCount = habits.size,
                        pct = pct,
                    )
                )
                dayIndex += 1
            }
        }

        // Longest active streak (days with >= 1 completed habit across month boundaries)
        var longestStreak = 0
        var runningStreak = 0
        yearDays.forEach { d ->
            if (d.completedCount > 0) {
                runningStreak += 1
                if (runningStreak > longestStreak) longestStreak = runningStreak
            } else {
                runningStreak = 0
            }
        }

        // Best calendar week (Monday-start weeks across 2027)
        var bestWeekPct = 0
        var weekDone = 0
        var weekTotal = 0
        yearDays.forEachIndexed { idx, d ->
            if (d.habitCount > 0) {
                weekDone += d.completedCount
                weekTotal += d.habitCount
            }
            val isSunday = d.dayOfWeek == 0
            val isLastDay = idx == yearDays.lastIndex
            if (isSunday || isLastDay) {
                if (weekTotal > 0 && weekDone > 0) {
                    val weekPct = ((weekDone.toFloat() / weekTotal.toFloat()) * 100f).roundToInt()
                    if (weekPct > bestWeekPct) bestWeekPct = weekPct
                }
                weekDone = 0
                weekTotal = 0
            }
        }

        val achievements = listOf(
            // DAY ACHIEVEMENTS
            Achievement(
                id = "day_first_check",
                scope = AchievementScope.DAY,
                title = "First Step",
                description = "Check off your very first habit in 2027.",
                icon = AchievementIcon.CHECK,
                current = totalChecks,
                target = 1,
                unit = "check",
            ),
            Achievement(
                id = "day_halfway",
                scope = AchievementScope.DAY,
                title = "Halfway Hero",
                description = "Complete at least 50% of your habits in one day.",
                icon = AchievementIcon.SPARK,
                current = bestDayPct,
                target = 50,
                unit = "%",
            ),
            Achievement(
                id = "day_strong",
                scope = AchievementScope.DAY,
                title = "Power Day",
                description = "Hit 80% or more of your habits in a single day.",
                icon = AchievementIcon.BOLT,
                current = bestDayPct,
                target = 80,
                unit = "%",
            ),
            Achievement(
                id = "day_perfect_1",
                scope = AchievementScope.DAY,
                title = "Perfect Day",
                description = "Complete 100% of your habits on any day.",
                icon = AchievementIcon.STAR,
                current = perfectDays,
                target = 1,
                unit = "day",
            ),
            Achievement(
                id = "day_perfect_3",
                scope = AchievementScope.DAY,
                title = "Triple Perfect",
                description = "Earn 3 perfect 100% completion days.",
                icon = AchievementIcon.STAR,
                current = perfectDays,
                target = 3,
                unit = "days",
            ),
            Achievement(
                id = "day_perfect_10",
                scope = AchievementScope.DAY,
                title = "Daily Legend",
                description = "Achieve 10 perfect 100% days across 2027.",
                icon = AchievementIcon.CROWN,
                current = perfectDays,
                target = 10,
                unit = "days",
            ),

            // WEEK ACHIEVEMENTS
            Achievement(
                id = "week_streak_3",
                scope = AchievementScope.WEEK,
                title = "Momentum Builder",
                description = "Log at least one habit for 3 days in a row.",
                icon = AchievementIcon.FLAME,
                current = longestStreak,
                target = 3,
                unit = "days",
            ),
            Achievement(
                id = "week_streak_7",
                scope = AchievementScope.WEEK,
                title = "Full-Week Streak",
                description = "Stay active for 7 consecutive days.",
                icon = AchievementIcon.FLAME,
                current = longestStreak,
                target = 7,
                unit = "days",
            ),
            Achievement(
                id = "week_streak_14",
                scope = AchievementScope.WEEK,
                title = "Two-Week Rhythm",
                description = "Maintain a 14-day habit streak.",
                icon = AchievementIcon.BOLT,
                current = longestStreak,
                target = 14,
                unit = "days",
            ),
            Achievement(
                id = "week_streak_30",
                scope = AchievementScope.WEEK,
                title = "30-Day Unbreakable",
                description = "Keep your streak alive for 30 straight days.",
                icon = AchievementIcon.CROWN,
                current = longestStreak,
                target = 30,
                unit = "days",
            ),
            Achievement(
                id = "week_solid",
                scope = AchievementScope.WEEK,
                title = "Solid Week",
                description = "Finish any calendar week at 70% completion.",
                icon = AchievementIcon.CALENDAR_WEEK,
                current = bestWeekPct,
                target = 70,
                unit = "%",
            ),
            Achievement(
                id = "week_unstoppable",
                scope = AchievementScope.WEEK,
                title = "Unstoppable Week",
                description = "Finish any calendar week at 90% or higher.",
                icon = AchievementIcon.TROPHY,
                current = bestWeekPct,
                target = 90,
                unit = "%",
            ),

            // MONTH ACHIEVEMENTS
            Achievement(
                id = "month_goal_first",
                scope = AchievementScope.MONTH,
                title = "Goal Getter",
                description = "Complete your first monthly goal.",
                icon = AchievementIcon.FLAG,
                current = totalGoalsDone,
                target = 1,
                unit = "goal",
            ),
            Achievement(
                id = "month_target_hit",
                scope = AchievementScope.MONTH,
                title = "Target Crusher",
                description = "Reach a habit's full monthly target days.",
                icon = AchievementIcon.TARGET,
                current = targetsHit,
                target = 1,
                unit = "target",
            ),
            Achievement(
                id = "month_strong",
                scope = AchievementScope.MONTH,
                title = "Strong Month",
                description = "Complete 75% or more of any month's planned checks.",
                icon = AchievementIcon.MEDAL,
                current = bestMonthPct,
                target = 75,
                unit = "%",
            ),
            Achievement(
                id = "month_golden",
                scope = AchievementScope.MONTH,
                title = "Golden Month",
                description = "Reach 90%+ completion in any month.",
                icon = AchievementIcon.TROPHY,
                current = bestMonthPct,
                target = 90,
                unit = "%",
            ),
            Achievement(
                id = "month_goal_sweep",
                scope = AchievementScope.MONTH,
                title = "Goal Sweep",
                description = "Finish every goal listed for a single month.",
                icon = AchievementIcon.SWEEP,
                current = perfectGoalMonths,
                target = 1,
                unit = "month",
            ),
            Achievement(
                id = "month_quarter_champ",
                scope = AchievementScope.MONTH,
                title = "Quarter Champion",
                description = "Hit 75%+ completion in 3 different months.",
                icon = AchievementIcon.CROWN,
                current = strongMonths,
                target = 3,
                unit = "months",
            ),
        )

        val unlockedCount = achievements.count { it.unlocked }
        return AchievementSummary(
            achievements = achievements,
            unlockedCount = unlockedCount,
            totalCount = achievements.size,
            longestStreak = longestStreak,
            perfectDays = perfectDays,
            bestWeekPct = bestWeekPct,
            strongMonths = strongMonths,
        )
    }
}
