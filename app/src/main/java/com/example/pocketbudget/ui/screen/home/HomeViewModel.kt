package com.example.pocketbudget.ui.screen.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.pocketbudget.data.Category
import com.example.pocketbudget.data.Currency
import com.example.pocketbudget.data.Expense
import com.example.pocketbudget.data.ExpenseDAO
import com.example.pocketbudget.data.Rates
import com.example.pocketbudget.data.Settings
import com.example.pocketbudget.data.SettingsDAO
import com.example.pocketbudget.network.FrankfurterAPI
import com.example.pocketbudget.util.valueIn
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import javax.inject.Inject

enum class PaceStatus(val label: String) {
    NO_BUDGET("No budget"),
    OVER("Over budget"),
    AHEAD("Ahead of pace"),
    ON_TRACK("On track")
}

data class MonthSummary(
    val budget: Double,
    val spent: Double,
    val left: Double,
    val pace: Double,
    val safePerDay: Double,
    val spentThisWeek: Double,
    val dayOfMonth: Int,
    val daysInMonth: Int,
    val daysLeft: Int,
    val status: PaceStatus
) {
    val spentFraction: Float get() = if (budget <= 0) 0f else (spent / budget).toFloat()
    val paceFraction: Float get() = dayOfMonth.toFloat() / daysInMonth
}

data class RecentExpense(val expense: Expense, val valueInMain: Double)

data class HomeUiState(
    val loading: Boolean = true,
    val summary: MonthSummary? = null,
    val mainCurrency: Currency = Currency.USD,
    val recent: List<RecentExpense> = emptyList(),
    val overLimit: List<Category> = emptyList(),
    val hasExpenses: Boolean = false
)

private const val AHEAD_TOLERANCE = 1.10

@HiltViewModel
class HomeViewModel @Inject constructor(
    expenseDao: ExpenseDAO,
    val settingsDao: SettingsDAO,
    val frankfurterAPI: FrankfurterAPI
) : ViewModel() {
    private val settings: Flow<Settings> = settingsDao.getSettings().map { it ?: Settings() }

    init {
        viewModelScope.launch {
            try {
                val response = frankfurterAPI.getLatestRates(Rates.BASE, Rates.SYMBOLS)
                Rates.fromResponse(response)?.let { rates ->
                    settingsDao.save(settings.first().copy(rateEur = rates.eur, rateHuf = rates.huf, ratesDate = rates.date))
                }
            } catch (e: Exception) {
            }
        }
    }

    val uiState: StateFlow<HomeUiState> =
        combine(expenseDao.getAll(), settings) { expenses, settings ->
            val today = LocalDate.now()
            val main = settings.mainCurrency
            val inMain = expenses.map { it to it.valueIn(main, settings.rates) }

            val summary = summarize(
                spending = inMain.map { (e, v) -> e.date to v },
                budget = settings.monthlyBudget,
                today = today
            )

            val month = YearMonth.from(today)
            val perCategory = inMain
                .filter { YearMonth.from(it.first.date) == month }
                .groupBy({ it.first.category }, { it.second })
                .mapValues { it.value.sum() }
            val overLimit = settings.limits
                .filter { (category, limit) -> (perCategory[category] ?: 0.0) > limit }
                .keys.toList()

            HomeUiState(
                loading = false,
                summary = summary,
                mainCurrency = main,
                recent = inMain.take(4).map { (e, v) -> RecentExpense(e, v) },
                overLimit = overLimit,
                hasExpenses = expenses.isNotEmpty()
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState())

    private fun summarize(spending: List<Pair<LocalDate, Double>>, budget: Double, today: LocalDate): MonthSummary {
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
