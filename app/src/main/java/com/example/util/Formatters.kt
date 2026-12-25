package com.example.util

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs

object Formatters {
    private val indianLocale = Locale("en", "IN")

    // Formats amounts in Indian numbering style (e.g., ₹1,25,000 or ₹1,25,000.50)
    fun formatRupee(amount: Double, showDecimals: Boolean = false): String {
        val isNegative = amount < -0.004
        val absVal = abs(amount)
        val formattedNumber = formatIndianNumber(absVal, showDecimals || (absVal % 1.0 > 0.004 && absVal < 100000))
        return if (isNegative) "-₹$formattedNumber" else "₹$formattedNumber"
    }

    fun formatRupeeCompact(amount: Double): String {
        val isNegative = amount < 0
        val absVal = abs(amount)
        val text = when {
            absVal >= 1_00_00_000 -> String.format(indianLocale, "%.1fCr", absVal / 1_00_00_000.0)
            absVal >= 1_00_000 -> String.format(indianLocale, "%.1fL", absVal / 1_00_000.0)
            absVal >= 10_000 -> String.format(indianLocale, "%.1fK", absVal / 1_000.0)
            else -> formatIndianNumber(absVal, false)
        }
        return if (isNegative) "-₹$text" else "₹$text"
    }

    private fun formatIndianNumber(value: Double, showDecimals: Boolean): String {
        val symbols = DecimalFormatSymbols(indianLocale)
        val pattern = if (showDecimals) "0.00" else "0"
        val raw = DecimalFormat(pattern, symbols).format(value)
        val parts = raw.split(".")
        val intPart = parts[0]
        val grouped = groupIndianDigits(intPart)
        return if (parts.size > 1 && parts[1] != "00") "$grouped.${parts[1]}" else grouped
    }

    private fun groupIndianDigits(digits: String): String {
        if (digits.length <= 3) return digits
        val lastThree = digits.takeLast(3)
        val remaining = digits.dropLast(3)
        val sb = StringBuilder()
        var count = 0
        for (i in remaining.length - 1 downTo 0) {
            sb.append(remaining[i])
            count++
            if (count == 2 && i != 0) {
                sb.append(',')
                count = 0
            }
        }
        return "${sb.reverse()},$lastThree"
    }

    fun formatDate(millis: Long): String {
        val sdf = SimpleDateFormat("dd/MM/yyyy", Locale.ENGLISH)
        return sdf.format(Date(millis))
    }

    fun formatDayMonth(millis: Long): String {
        val sdf = SimpleDateFormat("dd MMM", Locale.ENGLISH)
        return sdf.format(Date(millis))
    }

    fun formatMonthYearLabel(yearMonth: String): String {
        val parts = yearMonth.split("-")
        if (parts.size != 2) return yearMonth
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, parts[0].toIntOrNull() ?: get(Calendar.YEAR))
            set(Calendar.MONTH, (parts[1].toIntOrNull() ?: 1) - 1)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        return SimpleDateFormat("MMMM yyyy", Locale.ENGLISH).format(cal.time)
    }

    fun formatShortMonth(yearMonth: String): String {
        val parts = yearMonth.split("-")
        if (parts.size != 2) return yearMonth
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, parts[0].toIntOrNull() ?: get(Calendar.YEAR))
            set(Calendar.MONTH, (parts[1].toIntOrNull() ?: 1) - 1)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        return SimpleDateFormat("MMM", Locale.ENGLISH).format(cal.time)
    }

    fun currentYearMonth(): String {
        val cal = Calendar.getInstance()
        return yearMonthOf(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1)
    }

    fun yearMonthFromMillis(millis: Long): String {
        val cal = Calendar.getInstance().apply { timeInMillis = millis }
        return yearMonthOf(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1)
    }

    fun yearMonthOf(year: Int, monthOneBased: Int): String {
        return String.format(Locale.ENGLISH, "%04d-%02d", year, monthOneBased)
    }

    fun shiftYearMonth(yearMonth: String, deltaMonths: Int): String {
        val parts = yearMonth.split("-")
        val cal = Calendar.getInstance().apply {
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.YEAR, parts.getOrNull(0)?.toIntOrNull() ?: get(Calendar.YEAR))
            set(Calendar.MONTH, (parts.getOrNull(1)?.toIntOrNull() ?: 1) - 1)
            add(Calendar.MONTH, deltaMonths)
        }
        return yearMonthOf(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1)
    }

    fun startOfDay(millis: Long = System.currentTimeMillis()): Long {
        return Calendar.getInstance().apply {
            timeInMillis = millis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    fun endOfDay(millis: Long = System.currentTimeMillis()): Long {
        return Calendar.getInstance().apply {
            timeInMillis = millis
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 999)
        }.timeInMillis
    }

    fun isSameDay(a: Long, b: Long): Boolean {
        val ca = Calendar.getInstance().apply { timeInMillis = a }
        val cb = Calendar.getInstance().apply { timeInMillis = b }
        return ca.get(Calendar.YEAR) == cb.get(Calendar.YEAR) &&
            ca.get(Calendar.DAY_OF_YEAR) == cb.get(Calendar.DAY_OF_YEAR)
    }

    fun daysUntil(targetMillis: Long): Int {
        val todayStart = startOfDay()
        val targetStart = startOfDay(targetMillis)
        return ((targetStart - todayStart) / 86_400_000L).toInt()
    }

    fun addOneMonth(millis: Long): Long {
        return Calendar.getInstance().apply {
            timeInMillis = millis
            add(Calendar.MONTH, 1)
        }.timeInMillis
    }

    fun monthRange(yearMonth: String): Pair<Long, Long> {
        val parts = yearMonth.split("-")
        val year = parts.getOrNull(0)?.toIntOrNull() ?: Calendar.getInstance().get(Calendar.YEAR)
        val month = (parts.getOrNull(1)?.toIntOrNull() ?: 1) - 1
        val start = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month)
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val end = Calendar.getInstance().apply {
            timeInMillis = start.timeInMillis
            set(Calendar.DAY_OF_MONTH, getActualMaximum(Calendar.DAY_OF_MONTH))
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 999)
        }
        return start.timeInMillis to end.timeInMillis
    }

    fun weekRange(anchorMillis: Long = System.currentTimeMillis()): Pair<Long, Long> {
        val cal = Calendar.getInstance().apply {
            timeInMillis = anchorMillis
            firstDayOfWeek = Calendar.MONDAY
            set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val start = cal.timeInMillis
        cal.add(Calendar.DAY_OF_YEAR, 6)
        cal.set(Calendar.HOUR_OF_DAY, 23)
        cal.set(Calendar.MINUTE, 59)
        cal.set(Calendar.SECOND, 59)
        cal.set(Calendar.MILLISECOND, 999)
        return start to cal.timeInMillis
    }

    fun yearRange(year: Int): Pair<Long, Long> {
        val start = Calendar.getInstance().apply {
            set(year, Calendar.JANUARY, 1, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val end = Calendar.getInstance().apply {
            set(year, Calendar.DECEMBER, 31, 23, 59, 59)
            set(Calendar.MILLISECOND, 999)
        }.timeInMillis
        return start to end
    }

    fun parsePositiveAmount(raw: String): Double? {
        val cleaned = raw.trim().replace(",", "").replace("₹", "")
        if (cleaned.isEmpty()) return null
        val value = cleaned.toDoubleOrNull() ?: return null
        return if (value > 0.0 && value.isFinite()) value else null
    }
}
