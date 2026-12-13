package com.example.pocketbudget.data

import androidx.room.TypeConverter
import java.time.LocalDate

class Converters {
    @TypeConverter
    fun fromDate(date: LocalDate): Long = date.toEpochDay()

    @TypeConverter
    fun toDate(epochDay: Long): LocalDate = LocalDate.ofEpochDay(epochDay)

    @TypeConverter
    fun fromLimits(limits: Map<Category, Double>): String =
        limits.entries.joinToString(",") { "${it.key.name}=${it.value}" }

    @TypeConverter
    fun toLimits(text: String): Map<Category, Double> =
        if (text.isEmpty()) emptyMap()
        else text.split(",").associate {
            val (name, amount) = it.split("=")
            Category.valueOf(name) to amount.toDouble()
        }
}
