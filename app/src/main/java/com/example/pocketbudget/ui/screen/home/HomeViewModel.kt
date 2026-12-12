package com.example.pocketbudget.ui.screen.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.pocketbudget.data.Category
import com.example.pocketbudget.data.Currency
import com.example.pocketbudget.data.Expense
import com.example.pocketbudget.data.ExpenseDAO
import com.example.pocketbudget.data.Rates
import com.example.pocketbudget.data.SettingsRepository
import com.example.pocketbudget.network.FrankfurterAPI
import com.example.pocketbudget.util.BudgetMath
import com.example.pocketbudget.util.MonthSummary
import com.example.pocketbudget.util.valueIn
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import javax.inject.Inject

data class RecentExpense(val expense: Expense, val valueInMain: Double)

data class HomeUiState(
    val loading: Boolean = true,
    val summary: MonthSummary? = null,
    val mainCurrency: Currency = Currency.USD,
    val recent: List<RecentExpense> = emptyList(),
    val overLimit: List<Category> = emptyList(),   // categories over their limit this month
    val hasExpenses: Boolean = false
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    expenseDao: ExpenseDAO,
    val settingsRepository: SettingsRepository,
    val frankfurterAPI: FrankfurterAPI
) : ViewModel() {

    init {
        // Home is the first screen, so the rates are refreshed on every app start
        viewModelScope.launch {
            try {
                val response = frankfurterAPI.getLatestRates(Rates.BASE, Rates.SYMBOLS)
                Rates.fromResponse(response)?.let { settingsRepository.saveRates(it) }
            } catch (e: Exception) {
                // offline / server error: the saved (or default) rates stay in use
            }
        }
    }

    // recomputed every time an expense or a setting changes
    val uiState: StateFlow<HomeUiState> =
        combine(expenseDao.getAll(), settingsRepository.settings) { expenses, settings ->
            val today = LocalDate.now()
            val main = settings.mainCurrency
            val inMain = expenses.map { it to it.valueIn(main, settings.rates) }

            val summary = BudgetMath.summarize(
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
}
