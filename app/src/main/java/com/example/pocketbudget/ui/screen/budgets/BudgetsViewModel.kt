package com.example.pocketbudget.ui.screen.budgets

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.pocketbudget.data.Category
import com.example.pocketbudget.data.Currency
import com.example.pocketbudget.data.Expense
import com.example.pocketbudget.data.ExpenseDAO
import com.example.pocketbudget.data.Rates
import com.example.pocketbudget.data.Settings
import com.example.pocketbudget.data.SettingsRepository
import com.example.pocketbudget.network.FrankfurterAPI
import com.example.pocketbudget.util.Money
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import retrofit2.HttpException
import java.time.LocalDate
import javax.inject.Inject

// state of the "Refresh rates" network call
sealed interface RatesUiState {
    object Init : RatesUiState
    object Loading : RatesUiState
    data class Success(val date: String) : RatesUiState
    data class Error(val errorMessage: String) : RatesUiState
}

@HiltViewModel
class BudgetsViewModel @Inject constructor(
    val settingsRepository: SettingsRepository,
    val frankfurterAPI: FrankfurterAPI,
    val expenseDao: ExpenseDAO
) : ViewModel() {

    // saved settings (main currency + the rates that are shown)
    val settings: StateFlow<Settings?> =
        settingsRepository.settings.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    var ratesUiState: RatesUiState by mutableStateOf(RatesUiState.Init)

    // editable texts, filled from the saved settings
    var budgetText by mutableStateOf("")
        private set
    val limitTexts = mutableStateMapOf<Category, String>()

    // one-time message for the Snackbar ("Saved", ...)
    var message by mutableStateOf<String?>(null)
        private set

    init {
        viewModelScope.launch { loadForm() }
    }

    fun refreshRates() {
        ratesUiState = RatesUiState.Loading

        viewModelScope.launch {
            try {
                val result = frankfurterAPI.getLatestRates(Rates.BASE, Rates.SYMBOLS)
                val rates = Rates.fromResponse(result)

                if (rates == null) {
                    ratesUiState = RatesUiState.Error("The server sent no rates, using the saved ones")
                } else {
                    // cached in DataStore, so the app works offline later
                    settingsRepository.saveRates(rates)
                    ratesUiState = RatesUiState.Success(rates.date ?: "")
                }

            } catch (e: HttpException) {
                // connection successful, but returns error code
                ratesUiState = RatesUiState.Error("Server error: ${e.code()}, using the saved rates")
            } catch (e: Exception) {
                // no internet, timeout, etc.
                ratesUiState = RatesUiState.Error("No connection, using the saved rates")
            }
        }
    }

    private suspend fun loadForm() {
        val saved = settingsRepository.settings.first()
        budgetText = if (saved.monthlyBudget > 0) plain(saved.monthlyBudget) else ""
        Category.entries.forEach { c -> limitTexts[c] = saved.limits[c]?.let { plain(it) } ?: "" }
    }

    // 600.0 -> "600"
    private fun plain(value: Double) = value.toBigDecimal().stripTrailingZeros().toPlainString()

    private fun isNumberText(text: String) =
        text.all { it.isDigit() || it == '.' || it == ',' } && text.count { it == '.' || it == ',' } <= 1

    fun onBudgetChange(text: String) {
        if (isNumberText(text)) budgetText = text
    }

    fun onLimitChange(category: Category, text: String) {
        if (isNumberText(text)) limitTexts[category] = text
    }

    fun saveBudget() {
        viewModelScope.launch {
            saveForm()
            message = "Saved"
        }
    }

    private suspend fun saveForm() {
        val main = settingsRepository.settings.first().mainCurrency
        settingsRepository.setBudget(Money.parseAmount(budgetText)?.let { Money.round(it, main) } ?: 0.0)
        Category.entries.forEach { c ->
            settingsRepository.setLimit(c, Money.parseAmount(limitTexts[c].orEmpty()))
        }
    }

    // saves what was typed, converts budget + limits to the new currency, then shows the converted values
    fun changeMainCurrency(currency: Currency) {
        viewModelScope.launch {
            saveForm()
            settingsRepository.setMainCurrency(currency)
            loadForm()
        }
    }

    fun messageShown() {
        message = null
    }

    // debug only: fills this month with some example expenses for the demo
    fun addDemoData() {
        viewModelScope.launch {
            val rates = settingsRepository.settings.first().rates
            val today = LocalDate.now()
            fun e(daysAgo: Long, amount: Double, currency: Currency, category: Category, note: String) =
                Expense(
                    amount = amount,
                    currency = currency,
                    rateToUsd = rates.rateFor(currency),
                    category = category,
                    note = note,
                    // stay inside the current month
                    date = today.minusDays(daysAgo.coerceAtMost(today.dayOfMonth - 1L))
                )
            expenseDao.insertAll(
                listOf(
                    e(0, 3500.0, Currency.HUF, Category.EATING_OUT, "Lunch with Ana"),
                    e(0, 12.0, Currency.EUR, Category.GROCERIES, "Spar"),
                    e(1, 8.5, Currency.USD, Category.TRANSPORT, "Uber"),
                    e(2, 15990.0, Currency.HUF, Category.SHOPPING, "Sneakers"),
                    e(3, 4.2, Currency.EUR, Category.EATING_OUT, "Coffee"),
                    e(4, 22000.0, Currency.HUF, Category.BILLS, "Phone + internet"),
                    e(6, 35.0, Currency.USD, Category.FUN, "Concert ticket"),
                    e(8, 9800.0, Currency.HUF, Category.GROCERIES, "Weekly groceries"),
                    e(10, 6.75, Currency.EUR, Category.HEALTH, "Pharmacy"),
                    e(12, 2400.0, Currency.HUF, Category.TRANSPORT, "Bus pass top-up"),
                )
            )
            message = "Demo expenses added"
        }
    }
}
