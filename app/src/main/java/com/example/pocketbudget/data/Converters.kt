package com.example.pocketbudget.data

import androidx.room.TypeConverter
import java.time.LocalDate

// Room can't store LocalDate, so it is saved as the number of days since 1970-01-01.
// (enums are stored as their name by Room automatically)
class Converters {
    @TypeConverter
    fun fromDate(date: LocalDate): Long = date.toEpochDay()

    @TypeConverter
    fun toDate(epochDay: Long): LocalDate = LocalDate.ofEpochDay(epochDay)
}
