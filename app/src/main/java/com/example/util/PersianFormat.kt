package com.example.util

/**
 * Persian numeral and integer Toman currency formatting utilities.
 * Money is strictly handled as Long integers — never Float or Double.
 */
object PersianFormat {

    private val PERSIAN_DIGITS = charArrayOf('۰', '۱', '۲', '۳', '۴', '۵', '۶', '۷', '۸', '۹')
    private const val MAX_AMOUNT_TOMAN = 999_999_999_999L

    fun toPersianDigits(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            when (ch) {
                in '0'..'9' -> sb.append(PERSIAN_DIGITS[ch - '0'])
                in '٠'..'٩' -> sb.append(PERSIAN_DIGITS[ch - '٠'])
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    fun toEnglishDigits(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            when (ch) {
                in '۰'..'۹' -> sb.append('0' + (ch - '۰'))
                in '٠'..'٩' -> sb.append('0' + (ch - '٠'))
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    /** Formats a Long with ASCII comma thousands separators and Persian digits. */
    fun formatNumber(value: Long): String {
        val negative = value < 0
        val absStr = if (value == Long.MIN_VALUE) "9223372036854775808" else kotlin.math.abs(value).toString()
        val sb = StringBuilder(absStr.length + absStr.length / 3 + 1)
        var count = 0
        for (i in absStr.length - 1 downTo 0) {
            if (count > 0 && count % 3 == 0) {
                sb.append(',')
            }
            sb.append(absStr[i])
            count++
        }
        if (negative) sb.append('-')
        return toPersianDigits(sb.reverse().toString())
    }

    fun formatToman(amount: Long): String = "${formatNumber(amount)} تومان"

    fun formatCompactToman(amount: Long): String {
        val abs = kotlin.math.abs(amount)
        val sign = if (amount < 0) "-" else ""
        return when {
            abs >= 1_000_000_000L -> {
                val whole = abs / 1_000_000_000L
                val tenths = (abs % 1_000_000_000L) / 100_000_000L
                if (tenths > 0) "${toPersianDigits("$sign$whole.$tenths")} میلیارد"
                else "${toPersianDigits("$sign$whole")} میلیارد"
            }
            abs >= 1_000_000L -> {
                val whole = abs / 1_000_000L
                val tenths = (abs % 1_000_000L) / 100_000L
                if (tenths > 0) "${toPersianDigits("$sign$whole.$tenths")} میلیون"
                else "${toPersianDigits("$sign$whole")} میلیون"
            }
            abs >= 1_000L -> "${formatNumber(amount / 1_000L)} هزار"
            else -> formatNumber(amount)
        }
    }

    fun parseAmount(raw: String): Long {
        val digitsOnly = toEnglishDigits(raw).filter { it in '0'..'9' }
        if (digitsOnly.isEmpty()) return 0L
        val parsed = digitsOnly.take(12).toLongOrNull() ?: return 0L
        return parsed.coerceAtMost(MAX_AMOUNT_TOMAN)
    }

    fun appendDigitsToRaw(currentRaw: String, digits: String): String {
        val cleanCurrent = toEnglishDigits(currentRaw).filter { it in '0'..'9' }.trimStart('0')
        val cleanAdd = toEnglishDigits(digits).filter { it in '0'..'9' }
        val combined = (cleanCurrent + cleanAdd).trimStart('0')
        if (combined.length > 12) return cleanCurrent
        return combined
    }

    /** Integer rounded percentage change from previous to current. Returns null if previous is 0. */
    fun computePercentChange(current: Long, previous: Long): Int? {
        if (previous <= 0L) return null
        val diff = current - previous
        return ((diff * 100L) / previous).toInt()
    }

    /** Integer percentage share (0..100). */
    fun computeSharePercent(part: Long, total: Long): Int {
        if (total <= 0L || part <= 0L) return 0
        return ((part * 100L) / total).toInt().coerceIn(0, 100)
    }
}
