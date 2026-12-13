package com.example.pocketbudget.data

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import java.time.LocalDate

data class ParsedExpense(
    val amount: Double?,
    val currency: Currency,
    val category: Category,
    val note: String,
    val date: LocalDate
)

object ParsedExpenseValidator {
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    fun validate(raw: String, today: LocalDate, fallbackCurrency: Currency): ParsedExpense? {
        val obj = try {
            val cleaned = raw.trim().removePrefix("```json").removePrefix("```").removeSuffix("```").trim()
            json.parseToJsonElement(cleaned) as? JsonObject
        } catch (e: Exception) {
            null
        } ?: return null

        fun text(key: String): String? = (obj[key] as? JsonPrimitive)?.contentOrNull?.trim()

        val amount = (obj["amount"] as? JsonPrimitive)?.doubleOrNull
            ?.takeIf { it > 0 && it.isFinite() }

        val category = Category.entries.firstOrNull { it.name.equals(text("category"), ignoreCase = true) }

        val currency = Currency.entries.firstOrNull { it.name.equals(text("currency"), ignoreCase = true) }
            ?: fallbackCurrency

        val date = try {
            LocalDate.parse(text("date") ?: "").takeIf { !it.isAfter(today) } ?: today
        } catch (e: Exception) {
            today
        }

        val note = text("note").orEmpty().take(60)

        if (amount == null && (category == null || category == Category.OTHER)) return null

        return ParsedExpense(amount, currency, category ?: Category.OTHER, note, date)
    }
}
