package com.example.data

import androidx.annotation.Keep
import androidx.compose.runtime.Immutable
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import kotlin.math.min
import kotlin.math.roundToInt

@Keep
@IgnoreExtraProperties
data class HabitRecord(
    @DocumentId val id: String = "",
    val monthKey: String = "Jan",
    val name: String = "",
    val target: Long = 31L,
    val sortOrder: Long = 0L,
    val completedDays: List<Long> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val targetInt: Int get() = target.toInt().coerceIn(1, 31)
    val sortOrderInt: Int get() = sortOrder.toInt().coerceAtLeast(0)
    val completedDaySet: Set<Int> get() = completedDays.map { it.toInt() }.toSet()

    fun isCompletedOn(dayNumber: Int): Boolean = completedDays.any { it.toInt() == dayNumber }
}

@Keep
@IgnoreExtraProperties
data class GoalRecord(
    @DocumentId val id: String = "",
    val monthKey: String = "Jan",
    val text: String = "",
    val done: Boolean = false,
    val sortOrder: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val sortOrderInt: Int get() = sortOrder.toInt().coerceAtLeast(0)
}

@Keep
@IgnoreExtraProperties
data class TrackerMetaRecord(
    @DocumentId val id: String = "",
    val seeded: Boolean = false,
    val activeTab: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Immutable
data class MonthStats(
    val month: MonthInfo,
    val habitCount: Int,
    val planned: Int,
    val done: Int,
    val pct: Int,
    val rawPct: Float,
    val goalsDone: Int,
    val goalsTotal: Int,
    val dailyScores: List<Int>,
)

@Immutable
data class AnnualStats(
    val totalDone: Int,
    val totalPlanned: Int,
    val overallPct: Int,
    val bestMonthName: String,
    val bestMonthKey: String?,
    val totalGoalsDone: Int,
    val totalGoals: Int,
    val rows: List<MonthStats>,
)

object TrackerStatsCalculator {
    fun computeMonthStats(
        month: MonthInfo,
        habits: List<HabitRecord>,
        goals: List<GoalRecord>,
    ): MonthStats {
        val planned = habits.sumOf { it.targetInt }
        val done = habits.sumOf { h ->
            h.completedDaySet.count { day -> day in 1..month.days }
        }
        val rawPct = if (planned > 0) (done.toFloat() / planned.toFloat()) * 100f else 0f
        val pct = if (planned > 0) min(100, rawPct.roundToInt()) else 0
        val goalsDone = goals.count { it.done }
        val dailyScores = (1..month.days).map { day ->
            if (habits.isEmpty()) 0
            else {
                val count = habits.count { it.isCompletedOn(day) }
                ((count.toFloat() / habits.size.toFloat()) * 100f).roundToInt()
            }
        }
        return MonthStats(
            month = month,
            habitCount = habits.size,
            planned = planned,
            done = done,
            pct = pct,
            rawPct = rawPct,
            goalsDone = goalsDone,
            goalsTotal = goals.size,
            dailyScores = dailyScores,
        )
    }

    fun computeAnnualStats(
        habitsByMonth: Map<String, List<HabitRecord>>,
        goalsByMonth: Map<String, List<GoalRecord>>,
    ): AnnualStats {
        var totalDone = 0
        var totalPlanned = 0
        var totalGoalsDone = 0
        var totalGoals = 0
        var bestMonth: MonthInfo? = null
        var bestRaw = 0f

        val rows = Calendar2027.MONTHS.map { month ->
            val stats = computeMonthStats(
                month = month,
                habits = habitsByMonth[month.key].orEmpty(),
                goals = goalsByMonth[month.key].orEmpty(),
            )
            totalDone += stats.done
            totalPlanned += stats.planned
            totalGoalsDone += stats.goalsDone
            totalGoals += stats.goalsTotal
            if (stats.done > 0 && stats.rawPct > bestRaw) {
                bestRaw = stats.rawPct
                bestMonth = month
            }
            stats
        }

        val overallPct = if (totalPlanned > 0) {
            min(100, ((totalDone.toFloat() / totalPlanned.toFloat()) * 100f).roundToInt())
        } else 0

        return AnnualStats(
            totalDone = totalDone,
            totalPlanned = totalPlanned,
            overallPct = overallPct,
            bestMonthName = bestMonth?.name ?: "—",
            bestMonthKey = bestMonth?.key,
            totalGoalsDone = totalGoalsDone,
            totalGoals = totalGoals,
            rows = rows,
        )
    }
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
