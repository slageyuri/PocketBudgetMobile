package com.example.pocketbudget.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.example.pocketbudget.util.Money
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

data class Settings(
    val monthlyBudget: Double,          // in mainCurrency, 0 = not set yet
    val mainCurrency: Currency,         // currency used to show totals
    val lastCurrency: Currency,         // the Add screen starts with this one
    val limits: Map<Category, Double>,  // optional limit per category, in mainCurrency
    val rates: Rates
)

@Singleton
class SettingsRepository @Inject constructor(
    private val dataStore: DataStore<Preferences>
) {
    private object Keys {
        val BUDGET = doublePreferencesKey("monthlyBudget")
        val MAIN_CURRENCY = stringPreferencesKey("mainCurrency")
        val LAST_CURRENCY = stringPreferencesKey("lastCurrency")
        val RATE_EUR = doublePreferencesKey("rateEur")
        val RATE_HUF = doublePreferencesKey("rateHuf")
        val RATES_DATE = stringPreferencesKey("ratesDate")
        fun limit(category: Category) = doublePreferencesKey("limit_${category.name}")
    }

    val settings: Flow<Settings> = dataStore.data.map { prefs ->
        Settings(
            monthlyBudget = prefs[Keys.BUDGET] ?: 0.0,
            mainCurrency = currencyOf(prefs[Keys.MAIN_CURRENCY], Currency.USD),
            lastCurrency = currencyOf(prefs[Keys.LAST_CURRENCY], Currency.USD),
            limits = Category.entries
                .mapNotNull { c -> prefs[Keys.limit(c)]?.let { c to it } }
                .toMap(),
            rates = Rates(
                eur = prefs[Keys.RATE_EUR] ?: Rates.DEFAULT.eur,
                huf = prefs[Keys.RATE_HUF] ?: Rates.DEFAULT.huf,
                date = prefs[Keys.RATES_DATE]
            )
        )
    }

    suspend fun setBudget(amount: Double) {
        dataStore.edit { it[Keys.BUDGET] = amount }
    }

    // null or 0 removes the limit
    suspend fun setLimit(category: Category, amount: Double?) {
        dataStore.edit {
            if (amount == null || amount <= 0) it.remove(Keys.limit(category))
            else it[Keys.limit(category)] = amount
        }
    }

    suspend fun setLastCurrency(currency: Currency) {
        dataStore.edit { it[Keys.LAST_CURRENCY] = currency.name }
    }

    // the budget and the limits are stored in the main currency,
    // so when it changes they are converted at the current rate
    suspend fun setMainCurrency(newCurrency: Currency) {
        dataStore.edit { prefs ->
            val old = currencyOf(prefs[Keys.MAIN_CURRENCY], Currency.USD)
            if (old == newCurrency) return@edit
            val rates = Rates(
                prefs[Keys.RATE_EUR] ?: Rates.DEFAULT.eur,
                prefs[Keys.RATE_HUF] ?: Rates.DEFAULT.huf,
                null
            )
            fun convert(amount: Double) = Money.round(
                Money.convert(amount, rates.rateFor(old), rates.rateFor(newCurrency)),
                newCurrency
            )
            prefs[Keys.BUDGET]?.let { prefs[Keys.BUDGET] = convert(it) }
            Category.entries.forEach { c ->
                prefs[Keys.limit(c)]?.let { prefs[Keys.limit(c)] = convert(it) }
            }
            prefs[Keys.MAIN_CURRENCY] = newCurrency.name
        }
    }

    suspend fun saveRates(rates: Rates) {
        dataStore.edit {
            it[Keys.RATE_EUR] = rates.eur
            it[Keys.RATE_HUF] = rates.huf
            rates.date?.let { d -> it[Keys.RATES_DATE] = d }
        }
    }

    private fun currencyOf(name: String?, default: Currency) =
        Currency.entries.firstOrNull { it.name == name } ?: default
}
