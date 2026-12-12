package com.example.pocketbudget.ui.screen.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.pocketbudget.data.Currency
import com.example.pocketbudget.data.Expense
import com.example.pocketbudget.data.ExpenseDAO
import com.example.pocketbudget.data.SettingsRepository
import com.example.pocketbudget.ui.screen.home.RecentExpense
import com.example.pocketbudget.util.valueIn
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

// one day in the list: header (date + total) and its expenses
data class DayGroup(
    val date: LocalDate,
    val total: Double,          // in the main currency
    val currency: Currency,     // the main currency
    val items: List<RecentExpense>
)

data class HistoryUiState(
    val loading: Boolean = true,
    val mainCurrency: Currency = Currency.USD,
    val days: List<DayGroup> = emptyList()
)

@HiltViewModel
class HistoryViewModel @Inject constructor(
    val expenseDao: ExpenseDAO,
    settingsRepository: SettingsRepository
) : ViewModel() {

    val uiState: StateFlow<HistoryUiState> =
        combine(expenseDao.getAll(), settingsRepository.settings) { expenses, settings ->
            val main = settings.mainCurrency
            // the DAO already returns them newest first, groupBy keeps that order
            val days = expenses
                .groupBy { it.date }
                .map { (date, list) ->
                    val items = list.map { RecentExpense(it, it.valueIn(main, settings.rates)) }
                    DayGroup(date, items.sumOf { it.valueInMain }, main, items)
                }
            HistoryUiState(loading = false, mainCurrency = main, days = days)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HistoryUiState())

    fun deleteExpense(expense: Expense) {
        viewModelScope.launch {
            expenseDao.delete(expense)
        }
    }
}
