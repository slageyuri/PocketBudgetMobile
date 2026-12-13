package com.example.pocketbudget.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import java.time.LocalDate

@Entity(tableName = "expenses")
data class Expense(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "amount") val amount: Double,
    @ColumnInfo(name = "currency") val currency: Currency,
    @ColumnInfo(name = "rateToUsd") val rateToUsd: Double,
    @ColumnInfo(name = "category") val category: Category,
    @ColumnInfo(name = "note") val note: String,
    @ColumnInfo(name = "date") val date: LocalDate,
    @ColumnInfo(name = "createdAt") val createdAt: Long = System.currentTimeMillis()
)
