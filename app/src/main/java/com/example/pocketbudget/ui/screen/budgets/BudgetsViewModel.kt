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
import com.example.pocketbudget.data.SettingsDAO
import com.example.pocketbudget.network.FrankfurterAPI
import com.example.pocketbudget.util.Money
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import retrofit2.HttpException
import java.time.LocalDate
import javax.inject.Inject

sealed interface RatesUiState {
    object Init : RatesUiState
    object Loading : RatesUiState
    data class Success(val date: String) : RatesUiState
    data class Error(val errorMessage: String) : RatesUiState
}

@HiltViewModel
class BudgetsViewModel @Inject constructor(
    val settingsDao: SettingsDAO,
    val frankfurterAPI: FrankfurterAPI,
    val expenseDao: ExpenseDAO
) : ViewModel() {
    private val savedSettings: Flow<Settings> = settingsDao.getSettings().map { it ?: Settings() }

    val settings: StateFlow<Settings?> =
        savedSettings.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    var ratesUiState: RatesUiState by mutableStateOf(RatesUiState.Init)

    var budgetText by mutableStateOf("")
        private set
    val limitTexts = mutableStateMapOf<Category, String>()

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
                    settingsDao.save(savedSettings.first().copy(rateEur = rates.eur, rateHuf = rates.huf, ratesDate = rates.date))
                    ratesUiState = RatesUiState.Success(rates.date ?: "")
                }

            } catch (e: HttpException) {
                ratesUiState = RatesUiState.Error("Server error: ${e.code()}, using the saved rates")
            } catch (e: Exception) {
                ratesUiState = RatesUiState.Error("No connection, using the saved rates")
            }
        }
    }

    private suspend fun loadForm() {
        val saved = savedSettings.first()
        budgetText = if (saved.monthlyBudget > 0) plain(saved.monthlyBudget) else ""
        Category.entries.forEach { c -> limitTexts[c] = saved.limits[c]?.let { plain(it) } ?: "" }
    }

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
        val saved = savedSettings.first()
        val budget = Money.parseAmount(budgetText)?.let { Money.round(it, saved.mainCurrency) } ?: 0.0
        val limits = Category.entries
            .mapNotNull { c -> Money.parseAmount(limitTexts[c].orEmpty())?.takeIf { it > 0 }?.let { c to it } }
            .toMap()
        settingsDao.save(saved.copy(monthlyBudget = budget, limits = limits))
    }

    private suspend fun setMainCurrency(newCurrency: Currency) {
        val saved = savedSettings.first()
        val old = saved.mainCurrency
        if (old == newCurrency) return
        fun convert(amount: Double) = Money.round(
            Money.convert(amount, saved.rates.rateFor(old), saved.rates.rateFor(newCurrency)),
            newCurrency
        )
        settingsDao.save(
            saved.copy(
                mainCurrency = newCurrency,
                monthlyBudget = convert(saved.monthlyBudget),
                limits = saved.limits.mapValues { convert(it.value) }
            )
        )
    }

    fun changeMainCurrency(currency: Currency) {
        viewModelScope.launch {
            saveForm()
            setMainCurrency(currency)
            loadForm()
        }
    }

    fun messageShown() {
        message = null
    }

    fun addDemoData() {
        viewModelScope.launch {
            val rates = savedSettings.first().rates
            val today = LocalDate.now()
            fun e(daysAgo: Long, amount: Double, currency: Currency, category: Category, note: String) =
                Expense(
                    amount = amount,
                    currency = currency,
                    rateToUsd = rates.rateFor(currency),
                    category = category,
                    note = note,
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
