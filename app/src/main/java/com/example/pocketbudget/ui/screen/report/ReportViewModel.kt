package com.example.pocketbudget.ui.screen.report

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.pocketbudget.data.Category
import com.example.pocketbudget.data.Currency
import com.example.pocketbudget.data.ExpenseDAO
import com.example.pocketbudget.data.SettingsRepository
import com.example.pocketbudget.util.valueIn
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate
import java.time.YearMonth
import javax.inject.Inject

data class CategoryTotal(
    val category: Category,
    val spent: Double,      // in the main currency
    val limit: Double?      // null = no limit
) {
    val overLimit: Boolean get() = limit != null && spent > limit
}

data class ReportUiState(
    val loading: Boolean = true,
    val mainCurrency: Currency = Currency.USD,
    val month: YearMonth = YearMonth.now(),
    val totals: List<CategoryTotal> = emptyList(),  // all 8 categories in enum order (for the chart)
    val total: Double = 0.0
)

@HiltViewModel
class ReportViewModel @Inject constructor(
    expenseDao: ExpenseDAO,
    settingsRepository: SettingsRepository
) : ViewModel() {

    private val month = YearMonth.from(LocalDate.now())

    val uiState: StateFlow<ReportUiState> = combine(
        expenseDao.getBetween(month.atDay(1), month.atEndOfMonth()),
        settingsRepository.settings
    ) { expenses, settings ->
        val main = settings.mainCurrency
        val sums = expenses
            .groupBy { it.category }
            .mapValues { (_, list) -> list.sumOf { it.valueIn(main, settings.rates) } }
        val totals = Category.entries.map { CategoryTotal(it, sums[it] ?: 0.0, settings.limits[it]) }
        ReportUiState(
            loading = false,
            mainCurrency = main,
            month = month,
            totals = totals,
            total = totals.sumOf { it.spent }
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ReportUiState())
}
