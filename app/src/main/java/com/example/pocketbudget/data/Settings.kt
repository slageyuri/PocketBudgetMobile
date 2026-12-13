package com.example.pocketbudget.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "settings")
data class Settings(
    @PrimaryKey val id: Int = 0,
    @ColumnInfo(name = "monthlyBudget") val monthlyBudget: Double = 0.0,
    @ColumnInfo(name = "mainCurrency") val mainCurrency: Currency = Currency.USD,
    @ColumnInfo(name = "lastCurrency") val lastCurrency: Currency = Currency.USD,
    @ColumnInfo(name = "limits") val limits: Map<Category, Double> = emptyMap(),
    @ColumnInfo(name = "rateEur") val rateEur: Double = Rates.DEFAULT.eur,
    @ColumnInfo(name = "rateHuf") val rateHuf: Double = Rates.DEFAULT.huf,
    @ColumnInfo(name = "ratesDate") val ratesDate: String? = null
) {
    val rates: Rates get() = Rates(rateEur, rateHuf, ratesDate)
}
