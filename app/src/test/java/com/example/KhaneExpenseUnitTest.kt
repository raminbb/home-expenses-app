package com.example

import com.example.data.model.DefaultCategories
import com.example.util.JalaliCalendar
import com.example.util.JalaliDate
import com.example.util.JalaliYearMonth
import com.example.util.PersianFormat
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class KhaneExpenseUnitTest {

    @Test
    fun gregorian_2026_12_22_is_1_dey_1405() {
        val jalali = JalaliCalendar.gregorianToJalali(2026, 12, 22)
        assertEquals(JalaliDate(1405, 10, 1), jalali)
        assertEquals("۱ دی ۱۴۰۵", jalali.formatLong())
        assertEquals(Triple(2026, 12, 22), jalali.toGregorian())
    }

    @Test
    fun nowruz_and_leap_year_boundaries_are_exact() {
        // 1403 was a leap year (30 Esfand 1403 == 2025-03-20, 1 Farvardin 1404 == 2025-03-21)
        assertTrue(JalaliCalendar.isLeapJalaliYear(1403))
        assertEquals(30, JalaliCalendar.jalaliMonthLength(1403, 12))
        assertEquals(JalaliDate(1403, 12, 30), JalaliCalendar.gregorianToJalali(2025, 3, 20))
        assertEquals(JalaliDate(1404, 1, 1), JalaliCalendar.gregorianToJalali(2025, 3, 21))

        // 1404 and 1405 are normal years (29 Esfand)
        assertFalse(JalaliCalendar.isLeapJalaliYear(1404))
        assertEquals(29, JalaliCalendar.jalaliMonthLength(1404, 12))
        assertEquals(JalaliDate(1405, 1, 1), JalaliCalendar.gregorianToJalali(2026, 3, 21))
        assertFalse(JalaliCalendar.isLeapJalaliYear(1405))
        assertEquals(29, JalaliCalendar.jalaliMonthLength(1405, 12))
    }

    @Test
    fun year_month_navigation_wraps_correctly() {
        val farvardin = JalaliYearMonth(1405, 1)
        assertEquals(JalaliYearMonth(1404, 12), farvardin.previous())
        val esfand = JalaliYearMonth(1405, 12)
        assertEquals(JalaliYearMonth(1406, 1), esfand.next())
    }

    @Test
    fun persian_format_handles_long_toman_without_floats() {
        assertEquals("۱,۲۵۰,۰۰۰", PersianFormat.formatNumber(1_250_000L))
        assertEquals("۱,۲۵۰,۰۰۰ تومان", PersianFormat.formatToman(1_250_000L))
        assertEquals(1_250_000L, PersianFormat.parseAmount("۱,۲۵۰,۰۰۰"))
        assertEquals("250000", PersianFormat.appendDigitsToRaw("250", "000"))
        assertEquals(25, PersianFormat.computePercentChange(125_000L, 100_000L))
        assertEquals(-20, PersianFormat.computePercentChange(80_000L, 100_000L))
        assertNull(PersianFormat.computePercentChange(50_000L, 0L))
    }

    @Test
    fun default_categories_match_exact_10_required_items() {
        val expected = listOf(
            "گوشت", "مرغ", "میوه", "سوپرمارکت", "کرایه",
            "قبض", "اینترنت", "لباس", "پزشکی", "پیش‌بینی‌نشده‌ها"
        )
        assertEquals(10, DefaultCategories.list.size)
        assertEquals(expected, DefaultCategories.list.map { it.name })
    }
}
