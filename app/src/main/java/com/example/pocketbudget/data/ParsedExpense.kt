package com.example.pocketbudget.data

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import java.time.LocalDate

// what Gemini understood from the sentence; the user still reviews it and taps Save
data class ParsedExpense(
    val amount: Double?,        // null = Gemini found no valid amount, leave the field empty
    val currency: Currency,
    val category: Category,
    val note: String,
    val date: LocalDate
)

// Never trust the model's output: everything is checked here.
// Pure Kotlin, so it is unit tested without Firebase (ExpenseParserValidationTest).
object ParsedExpenseValidator {

    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    /** @return null if the answer is junk / doesn't describe an expense */
    fun validate(raw: String, today: LocalDate, fallbackCurrency: Currency): ParsedExpense? {
        val obj = try {
            // sometimes models wrap JSON in ```json ... ``` even when asked not to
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

        // bad or future date -> today
        val date = try {
            LocalDate.parse(text("date") ?: "").takeIf { !it.isAfter(today) } ?: today
        } catch (e: Exception) {
            today
        }

        val note = text("note").orEmpty().take(60)

        // nothing useful (e.g. "asdf"): no amount and no real category
        if (amount == null && (category == null || category == Category.OTHER)) return null

        return ParsedExpense(amount, currency, category ?: Category.OTHER, note, date)
    }
}
