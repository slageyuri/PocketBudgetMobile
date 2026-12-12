package com.example.pocketbudget

import com.example.pocketbudget.data.ParsedExpenseValidator
import com.example.pocketbudget.data.Category
import com.example.pocketbudget.data.Currency
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class ExpenseParserValidationTest {

    private val today = LocalDate.of(2026, 12, 12)

    private fun validate(json: String, fallback: Currency = Currency.EUR) =
        ParsedExpenseValidator.validate(json, today, fallback)

    @Test
    fun valid() {
        val p = validate(
            """{"amount":3500,"currency":"HUF","category":"EATING_OUT","note":"Lunch with Ana","date":"2026-12-11"}"""
        )!!
        assertEquals(3500.0, p.amount!!, 1e-9)
        assertEquals(Currency.HUF, p.currency)
        assertEquals(Category.EATING_OUT, p.category)
        assertEquals("Lunch with Ana", p.note)
        assertEquals(LocalDate.of(2026, 12, 11), p.date)
    }

    @Test
    fun missingAmount_keepsTheRestButAmountIsNull() {
        val p = validate("""{"currency":"USD","category":"TRANSPORT","date":"2026-12-12"}""")!!
        assertNull(p.amount)
        assertEquals(Category.TRANSPORT, p.category)
        assertEquals("", p.note)
    }

    @Test
    fun zeroOrNegativeAmount_isDropped() {
        assertNull(validate("""{"amount":0,"currency":"USD","category":"FUN","date":"2026-12-12"}""")!!.amount)
        assertNull(validate("""{"amount":-5,"currency":"USD","category":"FUN","date":"2026-12-12"}""")!!.amount)
    }

    @Test
    fun badCategory_becomesOther() {
        val p = validate("""{"amount":8.5,"currency":"USD","category":"SPACESHIPS","date":"2026-12-12"}""")!!
        assertEquals(Category.OTHER, p.category)
    }

    @Test
    fun badDate_becomesToday() {
        assertEquals(today, validate("""{"amount":1,"currency":"USD","category":"FUN","date":"yesterday"}""")!!.date)
        assertEquals(today, validate("""{"amount":1,"currency":"USD","category":"FUN"}""")!!.date)
        // future dates are not allowed either
        assertEquals(today, validate("""{"amount":1,"currency":"USD","category":"FUN","date":"2027-01-01"}""")!!.date)
    }

    @Test
    fun unknownCurrency_usesFallback() {
        val p = validate("""{"amount":5,"currency":"GBP","category":"FUN","date":"2026-12-12"}""", Currency.HUF)!!
        assertEquals(Currency.HUF, p.currency)
    }

    @Test
    fun amountAsString_isAccepted() {
        assertEquals(12.0, validate("""{"amount":"12","currency":"EUR","category":"GROCERIES"}""")!!.amount!!, 1e-9)
    }

    @Test
    fun markdownFence_isStripped() {
        assertNotNull(validate("```json\n{\"amount\":3,\"currency\":\"EUR\",\"category\":\"FUN\"}\n```"))
    }

    @Test
    fun junk_returnsNull() {
        assertNull(validate("asdf"))
        assertNull(validate(""))
        assertNull(validate("[1,2,3]"))
        assertNull(validate("""{"amount": {"nested": true}}"""))
    }

    @Test
    fun nothingUseful_returnsNull() {
        // what Gemini answers for "asdf": no amount, category OTHER
        assertNull(validate("""{"currency":"USD","category":"OTHER","note":"asdf","date":"2026-12-12"}"""))
    }
}
