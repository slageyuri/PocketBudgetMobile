package com.example.pocketbudget.util

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

enum class PaceStatus(val label: String) {
    NO_BUDGET("No budget"),
    OVER("Over budget"),
    AHEAD("Ahead of pace"),
    ON_TRACK("On track")
}

data class MonthSummary(
    val budget: Double,
    val spent: Double,          // this month
    val left: Double,           // budget - spent (can be negative)
    val pace: Double,           // how much "should" be spent by today
    val safePerDay: Double,     // what can still be spent per day until the end of the month
    val spentThisWeek: Double,  // Monday..today
    val dayOfMonth: Int,
    val daysInMonth: Int,
    val daysLeft: Int,          // including today
    val status: PaceStatus
) {
    // 0..1 values for the PaceBar
    val spentFraction: Float get() = if (budget <= 0) 0f else (spent / budget).toFloat()
    val paceFraction: Float get() = dayOfMonth.toFloat() / daysInMonth
}

object BudgetMath {

    // ahead of pace = spent more than 10% over what the pace allows today
    private const val AHEAD_TOLERANCE = 1.10

    /**
     * @param spending (date, amount in the main currency) for every expense
     * @param budget monthly budget in the main currency (0 = not set)
     */
    fun summarize(spending: List<Pair<LocalDate, Double>>, budget: Double, today: LocalDate): MonthSummary {
        val month = YearMonth.from(today)
        val daysInMonth = month.lengthOfMonth()
        val dayOfMonth = today.dayOfMonth
        val daysLeft = daysInMonth - dayOfMonth + 1

        val spent = spending.filter { YearMonth.from(it.first) == month }.sumOf { it.second }
        val monday = today.with(DayOfWeek.MONDAY)
        val spentThisWeek = spending
            .filter { !it.first.isBefore(monday) && !it.first.isAfter(today) }
            .sumOf { it.second }

        val left = budget - spent
        val pace = budget * dayOfMonth / daysInMonth
        val safePerDay = maxOf(left, 0.0) / daysLeft

        val status = when {
            budget <= 0 -> PaceStatus.NO_BUDGET
            spent > budget -> PaceStatus.OVER
            spent > pace * AHEAD_TOLERANCE -> PaceStatus.AHEAD
            else -> PaceStatus.ON_TRACK
        }

        return MonthSummary(
            budget, spent, left, pace, safePerDay, spentThisWeek,
            dayOfMonth, daysInMonth, daysLeft, status
        )
    }
}
