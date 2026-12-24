package com.example.util

import java.util.Calendar
import java.util.TimeZone

/**
 * Immutable Jalali (Solar Hijri / Shamsi) calendar date.
 * Conversion uses the exact Jalaali astronomical break algorithm (verified against
 * 2026-12-22 == 1405/10/01, i.e., 1 Dey 1405).
 */
data class JalaliDate(
    val year: Int,
    val month: Int,
    val day: Int
) : Comparable<JalaliDate> {

    init {
        require(month in 1..12) { "Invalid Jalali month: $month" }
        require(day in 1..31) { "Invalid Jalali day: $day" }
    }

    /** Integer key YYYYMMDD for fast Room indexing, sorting, and month range queries. */
    val dateKey: Int
        get() = year * 10000 + month * 100 + day

    val yearMonth: JalaliYearMonth
        get() = JalaliYearMonth(year, month)

    override fun compareTo(other: JalaliDate): Int = dateKey.compareTo(other.dateKey)

    fun toGregorian(): Triple<Int, Int, Int> = JalaliCalendar.jalaliToGregorian(year, month, day)

    /** 0 = Saturday (شنبه) ... 6 = Friday (جمعه) */
    fun dayOfWeekIndex(): Int {
        val (gy, gm, gd) = toGregorian()
        val cal = Calendar.getInstance(TimeZone.getDefault()).apply {
            clear()
            set(gy, gm - 1, gd, 12, 0, 0)
        }
        return when (cal.get(Calendar.DAY_OF_WEEK)) {
            Calendar.SATURDAY -> 0
            Calendar.SUNDAY -> 1
            Calendar.MONDAY -> 2
            Calendar.TUESDAY -> 3
            Calendar.WEDNESDAY -> 4
            Calendar.THURSDAY -> 5
            Calendar.FRIDAY -> 6
            else -> 0
        }
    }

    fun dayOfWeekName(): String = JalaliCalendar.WEEKDAY_NAMES[dayOfWeekIndex()]

    fun monthName(): String = JalaliCalendar.MONTH_NAMES[month - 1]

    fun formatLong(): String = PersianFormat.toPersianDigits("$day ${monthName()} $year")

    fun formatShort(): String = PersianFormat.toPersianDigits("$day ${monthName()}")

    fun formatDayHeader(): String = "${dayOfWeekName()}، ${formatLong()}"

    fun formatIsoNumeric(): String =
        "%04d/%02d/%02d".format(year, month, day)

    companion object {
        fun fromDateKey(key: Int): JalaliDate {
            val y = key / 10000
            val m = (key % 10000) / 100
            val d = key % 100
            return JalaliDate(y, m, d)
        }

        fun today(): JalaliDate {
            val cal = Calendar.getInstance()
            return JalaliCalendar.gregorianToJalali(
                cal.get(Calendar.YEAR),
                cal.get(Calendar.MONTH) + 1,
                cal.get(Calendar.DAY_OF_MONTH)
            )
        }
    }
}

data class JalaliYearMonth(
    val year: Int,
    val month: Int
) : Comparable<JalaliYearMonth> {

    init {
        require(month in 1..12) { "Invalid Jalali month: $month" }
    }

    val key: Int
        get() = year * 100 + month

    val startDateKey: Int
        get() = year * 10000 + month * 100 + 1

    val endDateKey: Int
        get() = year * 10000 + month * 100 + lengthOfMonth()

    fun monthName(): String = JalaliCalendar.MONTH_NAMES[month - 1]

    fun formatTitle(): String = "${monthName()} ${PersianFormat.toPersianDigits(year.toString())}"

    fun lengthOfMonth(): Int = JalaliCalendar.jalaliMonthLength(year, month)

    fun previous(): JalaliYearMonth =
        if (month == 1) JalaliYearMonth(year - 1, 12) else JalaliYearMonth(year, month - 1)

    fun next(): JalaliYearMonth =
        if (month == 12) JalaliYearMonth(year + 1, 1) else JalaliYearMonth(year, month + 1)

    fun atDay(day: Int): JalaliDate = JalaliDate(year, month, day.coerceIn(1, lengthOfMonth()))

    override fun compareTo(other: JalaliYearMonth): Int = key.compareTo(other.key)

    companion object {
        fun current(): JalaliYearMonth = JalaliDate.today().yearMonth
    }
}

object JalaliCalendar {

    val MONTH_NAMES = listOf(
        "فروردین", "اردیبهشت", "خرداد",
        "تیر", "مرداد", "شهریور",
        "مهر", "آبان", "آذر",
        "دی", "بهمن", "اسفند"
    )

    val WEEKDAY_NAMES = listOf(
        "شنبه", "یکشنبه", "دوشنبه", "سه‌شنبه", "چهارشنبه", "پنجشنبه", "جمعه"
    )

    val WEEKDAY_SHORT = listOf("ش", "ی", "د", "س", "چ", "پ", "ج")

    // Exact Jalaali break years table (Behruz Birashk / Kazimierz Borkowski)
    private val BREAKS = intArrayOf(
        -61, 9, 38, 199, 426, 686, 756, 818, 1111, 1181,
        1210, 1635, 2060, 2097, 2192, 2262, 2324, 2394, 2456, 3178
    )

    private data class JalCalResult(val leap: Int, val gy: Int, val march: Int)

    private fun jalCal(jy: Int): JalCalResult {
        val bl = BREAKS.size
        val gy = jy + 621
        var leapJ = -14
        var jp = BREAKS[0]
        var jm = 0
        var jump = 0
        var n: Int

        require(jy >= jp && jy < BREAKS[bl - 1]) { "Invalid Jalaali year $jy" }

        for (i in 1 until bl) {
            jm = BREAKS[i]
            jump = jm - jp
            if (jy < jm) break
            leapJ += (jump / 33) * 8 + (jump % 33) / 4
            jp = jm
        }
        n = jy - jp
        leapJ += (n / 33) * 8 + ((n % 33) + 3) / 4
        if (jump % 33 == 4 && jump - n == 4) {
            leapJ += 1
        }
        val leapG = gy / 4 - ((gy / 100 + 1) * 3) / 4 - 150
        val march = 20 + leapJ - leapG

        if (jump - n < 6) {
            n = n - jump + ((jump + 4) / 33) * 33
        }
        var leap = (((n + 1) % 33) - 1) % 4
        if (leap == -1) leap = 4

        return JalCalResult(leap, gy, march)
    }

    fun isLeapJalaliYear(jy: Int): Boolean = jalCal(jy).leap == 0

    fun jalaliMonthLength(jy: Int, jm: Int): Int = when {
        jm <= 6 -> 31
        jm <= 11 -> 30
        isLeapJalaliYear(jy) -> 30
        else -> 29
    }

    // Match Jalaali-JS semantics: truncation toward zero (~~(a / b)) and remainder (a - ~~(a / b) * b)
    private fun div(a: Int, b: Int): Int = a / b
    private fun mod(a: Int, b: Int): Int = a % b

    private fun g2d(gy: Int, gm: Int, gd: Int): Int {
        var d = div((gy + div(gm - 8, 6) + 100100) * 1461, 4) +
            div(153 * mod(gm + 9, 12) + 2, 5) +
            gd - 34840408
        d = d - div(div(gy + 100100 + div(gm - 8, 6), 100) * 3, 4) + 752
        return d
    }

    private fun d2g(jdn: Int): Triple<Int, Int, Int> {
        var j = 4 * jdn + 139361631
        j += div(div(4 * jdn + 183187720, 146097) * 3, 4) * 4 - 3908
        val i = div(mod(j, 1461), 4) * 5 + 308
        val gd = div(mod(i, 153), 5) + 1
        val gm = mod(div(i, 153), 12) + 1
        val gy = div(j, 1461) - 100100 + div(8 - gm, 6)
        return Triple(gy, gm, gd)
    }

    private fun j2d(jy: Int, jm: Int, jd: Int): Int {
        val r = jalCal(jy)
        return g2d(r.gy, 3, r.march) + (jm - 1) * 31 - div(jm, 7) * (jm - 7) + jd - 1
    }

    private fun d2j(jdn: Int): JalaliDate {
        val (gy, _, _) = d2g(jdn)
        var jy = gy - 621
        val r = jalCal(jy)
        val jdn1f = g2d(gy, 3, r.march)
        var k = jdn - jdn1f
        val jm: Int
        val jd: Int
        if (k >= 0) {
            if (k <= 185) {
                jm = 1 + div(k, 31)
                jd = mod(k, 31) + 1
                return JalaliDate(jy, jm, jd)
            } else {
                k -= 186
            }
        } else {
            jy -= 1
            k += 179
            if (r.leap == 1) k += 1
        }
        jm = 7 + div(k, 30)
        jd = mod(k, 30) + 1
        return JalaliDate(jy, jm, jd)
    }

    fun gregorianToJalali(gy: Int, gm: Int, gd: Int): JalaliDate = d2j(g2d(gy, gm, gd))

    fun jalaliToGregorian(jy: Int, jm: Int, jd: Int): Triple<Int, Int, Int> = d2g(j2d(jy, jm, jd))
}
