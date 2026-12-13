package com.example.pocketbudget.util

import com.example.pocketbudget.data.Currency
import com.example.pocketbudget.data.Expense
import com.example.pocketbudget.data.Rates
import java.math.BigDecimal
import java.math.RoundingMode
import java.util.Locale

object Money {
    fun toUsd(amount: Double, rateToUsd: Double): Double = amount / rateToUsd

    fun fromUsd(usd: Double, rate: Double): Double = usd * rate

    fun convert(amount: Double, fromRate: Double, toRate: Double): Double =
        fromUsd(toUsd(amount, fromRate), toRate)

    fun round(amount: Double, currency: Currency): Double =
        BigDecimal.valueOf(amount).setScale(currency.decimals, RoundingMode.HALF_UP).toDouble()

    fun format(amount: Double, currency: Currency): String {
        val rounded = round(amount, currency)
        val number = String.format(Locale.US, "%,.${currency.decimals}f", kotlin.math.abs(rounded))
        val text = if (currency == Currency.HUF) "$number Ft" else "${currency.symbol}$number"
        return if (rounded < 0) "-$text" else text
    }

    fun parseAmount(text: String): Double? =
        text.trim().replace(',', '.').toDoubleOrNull()?.takeIf { it.isFinite() }
}

fun Expense.valueIn(currency: Currency, rates: Rates): Double =
    if (currency == this.currency) amount
    else Money.convert(amount, rateToUsd, rates.rateFor(currency))
