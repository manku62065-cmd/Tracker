package com.example.data

import androidx.compose.runtime.Immutable

@Immutable
data class MonthInfo(
    val key: String,
    val name: String,
    val days: Int,
    /** 0 = Sunday, 1 = Monday, ..., 6 = Saturday */
    val startDay: Int
) {
    fun weekdayLetterForDay(dayNumber: Int): String {
        val idx = (startDay + (dayNumber - 1)) % 7
        return Calendar2027.DAY_LETTERS[idx]
    }
}

data class SeedHabit(val name: String, val target: Int)

object Calendar2027 {
    val DAY_LETTERS = listOf("S", "M", "T", "W", "T", "F", "S")

    val MONTHS: List<MonthInfo> = listOf(
        MonthInfo("Jan", "January", 31, 5),    // Friday
        MonthInfo("Feb", "February", 28, 1),   // Monday
        MonthInfo("Mar", "March", 31, 1),      // Monday
        MonthInfo("Apr", "April", 30, 4),      // Thursday
        MonthInfo("May", "May", 31, 6),        // Saturday
        MonthInfo("Jun", "June", 30, 2),       // Tuesday
        MonthInfo("Jul", "July", 31, 4),       // Thursday
        MonthInfo("Aug", "August", 31, 0),     // Sunday
        MonthInfo("Sep", "September", 30, 3),  // Wednesday
        MonthInfo("Oct", "October", 31, 5),    // Friday
        MonthInfo("Nov", "November", 30, 1),   // Monday
        MonthInfo("Dec", "December", 31, 3),   // Wednesday
    )

    val DEFAULT_GOALS: List<String> = listOf(
        "Finish 2 books",
        "Run a 5K",
        "Sleep before 11 PM",
        "Learn one new skill",
        "Call family every Sunday",
        "Plan the next trip",
    )

    private val DEFAULT_HABITS_31 = listOf(
        SeedHabit("Wake up by 6 AM", 31),
        SeedHabit("Drink 3 L of water", 31),
        SeedHabit("Read 10 pages", 31),
        SeedHabit("Workout", 22),
        SeedHabit("No social media before 10 AM", 27),
        SeedHabit("Journal before bed", 22),
    )

    private val DEFAULT_HABITS_30 = listOf(
        SeedHabit("Wake up by 6 AM", 30),
        SeedHabit("Drink 3 L of water", 30),
        SeedHabit("Read 10 pages", 30),
        SeedHabit("Workout", 22),
        SeedHabit("No social media before 10 AM", 26),
        SeedHabit("Journal before bed", 20),
    )

    private val DEFAULT_HABITS_28 = listOf(
        SeedHabit("Wake up by 6 AM", 28),
        SeedHabit("Drink 3 L of water", 28),
        SeedHabit("Read 10 pages", 28),
        SeedHabit("Workout", 20),
        SeedHabit("No social media before 10 AM", 24),
        SeedHabit("Journal before bed", 20),
    )

    fun defaultHabitsFor(month: MonthInfo): List<SeedHabit> = when (month.days) {
        31 -> DEFAULT_HABITS_31
        30 -> DEFAULT_HABITS_30
        else -> DEFAULT_HABITS_28
    }

    fun monthByKey(key: String): MonthInfo = MONTHS.firstOrNull { it.key == key } ?: MONTHS.first()
}
