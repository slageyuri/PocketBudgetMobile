package com.example.pocketbudget.util

import com.example.pocketbudget.data.Currency
import com.example.pocketbudget.data.Expense
import com.example.pocketbudget.data.Rates
import java.math.BigDecimal
import java.math.RoundingMode
import java.util.Locale

// All money conversions are here, so they can be unit tested in one place.
// Rates are always "units per 1 USD" (USD = 1, EUR ≈ 0.87, HUF ≈ 330).
object Money {

    fun toUsd(amount: Double, rateToUsd: Double): Double = amount / rateToUsd

    fun fromUsd(usd: Double, rate: Double): Double = usd * rate

    // e.g. 3500 HUF -> EUR: convert(3500.0, 328.5, 0.869)
    fun convert(amount: Double, fromRate: Double, toRate: Double): Double =
        fromUsd(toUsd(amount, fromRate), toRate)

    // rounds to the currency's decimals (HUF: 0, USD/EUR: 2)
    fun round(amount: Double, currency: Currency): Double =
        BigDecimal.valueOf(amount).setScale(currency.decimals, RoundingMode.HALF_UP).toDouble()

    // "$1,234.50", "€12.00", "3,500 Ft", "-$5.00"
    fun format(amount: Double, currency: Currency): String {
        val rounded = round(amount, currency)
        val number = String.format(Locale.US, "%,.${currency.decimals}f", kotlin.math.abs(rounded))
        val text = if (currency == Currency.HUF) "$number Ft" else "${currency.symbol}$number"
        return if (rounded < 0) "-$text" else text
    }

    // parses what the user typed; accepts "12,5" as well as "12.5"
    fun parseAmount(text: String): Double? =
        text.trim().replace(',', '.').toDoubleOrNull()?.takeIf { it.isFinite() }
}

// value of a saved expense in another currency: the expense's own saved rate gets it to USD,
// today's rate gets it to the target currency
fun Expense.valueIn(currency: Currency, rates: Rates): Double =
    if (currency == this.currency) amount
    else Money.convert(amount, rateToUsd, rates.rateFor(currency))
