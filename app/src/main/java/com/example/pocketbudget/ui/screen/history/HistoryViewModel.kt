package com.example.pocketbudget.ui.screen.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.pocketbudget.data.Currency
import com.example.pocketbudget.data.Expense
import com.example.pocketbudget.data.ExpenseDAO
import com.example.pocketbudget.data.Settings
import com.example.pocketbudget.data.SettingsDAO
import com.example.pocketbudget.ui.screen.home.RecentExpense
import com.example.pocketbudget.util.valueIn
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

data class DayGroup(
    val date: LocalDate,
    val total: Double,
    val currency: Currency,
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
    settingsDao: SettingsDAO
) : ViewModel() {
    val uiState: StateFlow<HistoryUiState> =
        combine(expenseDao.getAll(), settingsDao.getSettings().map { it ?: Settings() }) { expenses, settings ->
            val main = settings.mainCurrency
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
