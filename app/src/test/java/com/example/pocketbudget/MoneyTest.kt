package com.example.pocketbudget

import com.example.pocketbudget.data.Category
import com.example.pocketbudget.data.Currency
import com.example.pocketbudget.data.Expense
import com.example.pocketbudget.data.Rates
import com.example.pocketbudget.util.BudgetMath
import com.example.pocketbudget.util.Money
import com.example.pocketbudget.util.PaceStatus
import com.example.pocketbudget.util.valueIn
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class MoneyTest {

    private val eps = 1e-9
    private val rates = Rates(eur = 0.869, huf = 328.5, date = "2026-12-11")

    // ---- conversions ----

    @Test
    fun toUsd_dividesByRate() {
        assertEquals(10.0, Money.toUsd(3285.0, 328.5), eps)
        assertEquals(12.0, Money.toUsd(12.0, 1.0), eps)
    }

    @Test
    fun fromUsd_multipliesByRate() {
        assertEquals(8.69, Money.fromUsd(10.0, 0.869), eps)
    }

    @Test
    fun convert_hufToEur_goesThroughUsd() {
        // 3285 HUF = 10 USD = 8.69 EUR
        assertEquals(8.69, Money.convert(3285.0, 328.5, 0.869), eps)
    }

    @Test
    fun valueIn_usesSavedRateForSourceAndTodaysRateForTarget() {
        // saved when 1 USD was 300 HUF -> 3000 HUF = 10 USD, even though today it's 328.5
        val e = Expense(
            amount = 3000.0, currency = Currency.HUF, rateToUsd = 300.0,
            category = Category.FUN, note = "", date = LocalDate.of(2026, 12, 1)
        )
        assertEquals(10.0, e.valueIn(Currency.USD, rates), eps)
        assertEquals(8.69, e.valueIn(Currency.EUR, rates), eps)
        // same currency: the amount itself
        assertEquals(3000.0, e.valueIn(Currency.HUF, rates), eps)
    }

    // ---- rounding + formatting ----

    @Test
    fun round_hufHasNoDecimals() {
        assertEquals(3501.0, Money.round(3500.5, Currency.HUF), eps)
        assertEquals(3500.0, Money.round(3500.49, Currency.HUF), eps)
    }

    @Test
    fun round_usdHasTwoDecimals() {
        assertEquals(2.68, Money.round(2.675, Currency.USD), eps)
        assertEquals(8.5, Money.round(8.5, Currency.USD), eps)
    }

    @Test
    fun format_eachCurrency() {
        assertEquals("$1,234.50", Money.format(1234.5, Currency.USD))
        assertEquals("€12.00", Money.format(12.0, Currency.EUR))
        assertEquals("3,500 Ft", Money.format(3499.6, Currency.HUF))
        assertEquals("-$5.00", Money.format(-5.0, Currency.USD))
        assertEquals("$0.00", Money.format(-0.001, Currency.USD))
    }

    @Test
    fun parseAmount_acceptsCommaAndDot() {
        assertEquals(12.5, Money.parseAmount("12,5")!!, eps)
        assertEquals(12.5, Money.parseAmount(" 12.5 ")!!, eps)
        assertNull(Money.parseAmount(""))
        assertNull(Money.parseAmount("abc"))
    }

    // ---- budget math ----

    @Test
    fun summarize_midMonth() {
        // December has 31 days, today is the 12th
        val today = LocalDate.of(2026, 12, 12)   // a Saturday, week started Monday the 7th
        val spending = listOf(
            LocalDate.of(2026, 12, 1) to 50.0,
            LocalDate.of(2026, 12, 7) to 30.0,
            LocalDate.of(2026, 12, 12) to 20.0,
            LocalDate.of(2026, 11, 30) to 999.0     // last month: not counted
        )
        val s = BudgetMath.summarize(spending, budget = 600.0, today = today)

        assertEquals(100.0, s.spent, eps)
        assertEquals(500.0, s.left, eps)
        assertEquals(600.0 * 12 / 31, s.pace, eps)
        assertEquals(20, s.daysLeft)
        assertEquals(25.0, s.safePerDay, eps)
        assertEquals(50.0, s.spentThisWeek, eps)
        assertEquals(PaceStatus.ON_TRACK, s.status)
    }

    @Test
    fun summarize_firstDayOfMonth() {
        val today = LocalDate.of(2026, 12, 1)
        val s = BudgetMath.summarize(listOf(today to 10.0), budget = 310.0, today = today)

        assertEquals(31, s.daysLeft)
        assertEquals(10.0, s.pace, eps)          // 310 * 1 / 31
        assertEquals(300.0 / 31, s.safePerDay, eps)
        assertEquals(PaceStatus.ON_TRACK, s.status)
    }

    @Test
    fun summarize_lastDayOfMonth_includesToday() {
        val today = LocalDate.of(2026, 2, 28)   // February 2026 has 28 days
        val s = BudgetMath.summarize(listOf(today to 100.0), budget = 400.0, today = today)

        assertEquals(1, s.daysLeft)
        assertEquals(400.0, s.pace, eps)
        assertEquals(300.0, s.safePerDay, eps)
    }

    @Test
    fun summarize_overBudget_safePerDayIsZero() {
        val today = LocalDate.of(2026, 12, 12)
        val s = BudgetMath.summarize(listOf(today to 700.0), budget = 600.0, today = today)

        assertEquals(-100.0, s.left, eps)
        assertEquals(0.0, s.safePerDay, eps)
        assertEquals(PaceStatus.OVER, s.status)
    }

    @Test
    fun summarize_aheadOfPace() {
        val today = LocalDate.of(2026, 12, 12)  // pace ≈ 232
        val s = BudgetMath.summarize(listOf(today to 300.0), budget = 600.0, today = today)
        assertEquals(PaceStatus.AHEAD, s.status)
    }

    @Test
    fun summarize_noBudget() {
        val today = LocalDate.of(2026, 12, 12)
        val s = BudgetMath.summarize(listOf(today to 30.0), budget = 0.0, today = today)
        assertEquals(PaceStatus.NO_BUDGET, s.status)
        assertEquals(30.0, s.spent, eps)
    }

    @Test
    fun summarize_weekCrossesMonthBoundary() {
        // Wednesday 2026-12-02, the week started Monday 2026-11-30
        val today = LocalDate.of(2026, 12, 2)
        val spending = listOf(
            LocalDate.of(2026, 11, 30) to 10.0,
            LocalDate.of(2026, 12, 2) to 5.0
        )
        val s = BudgetMath.summarize(spending, budget = 600.0, today = today)
        assertEquals(15.0, s.spentThisWeek, eps)
        assertEquals(5.0, s.spent, eps)
    }
}
