package com.example.util

import com.example.data.model.CurrencyOption
import com.example.data.model.DateFilterRange
import com.example.data.model.FinancialYearStart
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs

object CurrencyFormatter {

    fun format(
        amount: Double,
        currency: CurrencyOption = CurrencyOption.INR,
        includeDecimals: Boolean = true,
        showSign: Boolean = false
    ): String {
        val isNegative = amount < 0
        val absValue = abs(amount)
        val formattedNumber = if (currency.useIndianGrouping) {
            formatIndianNumber(absValue, includeDecimals)
        } else {
            formatWesternNumber(absValue, includeDecimals)
        }
        val signPrefix = when {
            isNegative -> "-"
            showSign && absValue > 0.0 -> "+"
            else -> ""
        }
        return "$signPrefix${currency.symbol}$formattedNumber"
    }

    /**
     * Splits formatted currency into major part (e.g. "₹18,450") and decimal part (e.g. ".00")
     * to match the exact RupeeFlow hero card display styling.
     */
    fun formatSplit(
        amount: Double,
        currency: CurrencyOption = CurrencyOption.INR
    ): Pair<String, String> {
        val full = format(amount, currency, includeDecimals = true)
        val dotIdx = full.lastIndexOf('.')
        return if (dotIdx > 0) {
            full.substring(0, dotIdx) to full.substring(dotIdx)
        } else {
            full to ".00"
        }
    }

    fun formatCompact(amount: Double, currency: CurrencyOption = CurrencyOption.INR): String {
        val isNegative = amount < 0
        val absVal = abs(amount)
        val prefix = if (isNegative) "-${currency.symbol}" else currency.symbol
        return when {
            currency.useIndianGrouping && absVal >= 10_000_000 ->
                String.format(Locale.US, "%s%.2fCr", prefix, absVal / 10_000_000.0)
            currency.useIndianGrouping && absVal >= 100_000 ->
                String.format(Locale.US, "%s%.2fL", prefix, absVal / 100_000.0)
            absVal >= 1_000 ->
                String.format(Locale.US, "%s%.1fK", prefix, absVal / 1_000.0)
            else -> format(amount, currency, includeDecimals = false)
        }
    }

    private fun formatIndianNumber(value: Double, includeDecimals: Boolean): String {
        val rounded = String.format(Locale.US, "%.2f", value)
        val parts = rounded.split(".")
        val intPart = parts[0]
        val decPart = parts.getOrElse(1) { "00" }

        val grouped = if (intPart.length <= 3) {
            intPart
        } else {
            val lastThree = intPart.takeLast(3)
            val rest = intPart.dropLast(3)
            val sb = StringBuilder()
            var count = 0
            for (i in rest.length - 1 downTo 0) {
                sb.append(rest[i])
                count++
                if (count == 2 && i > 0) {
                    sb.append(',')
                    count = 0
                }
            }
            sb.reverse().append(',').append(lastThree).toString()
        }
        return if (includeDecimals) "$grouped.$decPart" else grouped
    }

    private fun formatWesternNumber(value: Double, includeDecimals: Boolean): String {
        val rounded = String.format(Locale.US, "%.2f", value)
        val parts = rounded.split(".")
        val intPart = parts[0]
        val decPart = parts.getOrElse(1) { "00" }
        val grouped = intPart.reversed().chunked(3).joinToString(",").reversed()
        return if (includeDecimals) "$grouped.$decPart" else grouped
    }
}

object DateUtils {

    fun formatDate(millis: Long, pattern: String = "dd MMM yyyy"): String {
        return SimpleDateFormat(pattern, Locale.getDefault()).format(Date(millis))
    }

    fun formatDateTime(millis: Long, datePattern: String = "dd MMM yyyy"): String {
        val d = SimpleDateFormat(datePattern, Locale.getDefault()).format(Date(millis))
        val t = SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date(millis))
        return "$d, $t"
    }

    fun formatMonthYear(millis: Long): String =
        SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(Date(millis))

    fun formatShortMonth(millis: Long): String =
        SimpleDateFormat("MMM", Locale.getDefault()).format(Date(millis))

    fun formatDayKey(millis: Long): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(millis))

    fun formatMonthKey(millis: Long): String =
        SimpleDateFormat("yyyy-MM", Locale.US).format(Date(millis))

    fun startOfDay(millis: Long): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = millis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    fun endOfDay(millis: Long): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = millis
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 999)
        }
        return cal.timeInMillis
    }

    fun getDateRangeBounds(
        filter: DateFilterRange,
        referenceMillis: Long = System.currentTimeMillis(),
        customStart: Long? = null,
        customEnd: Long? = null,
        fyStart: FinancialYearStart = FinancialYearStart.APRIL
    ): Pair<Long, Long> {
        val cal = Calendar.getInstance().apply { timeInMillis = referenceMillis }
        return when (filter) {
            DateFilterRange.TODAY -> startOfDay(referenceMillis) to endOfDay(referenceMillis)
            DateFilterRange.THIS_WEEK -> {
                val startCal = (cal.clone() as Calendar).apply {
                    firstDayOfWeek = Calendar.MONDAY
                    set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)
                }
                val endCal = (startCal.clone() as Calendar).apply {
                    add(Calendar.DAY_OF_YEAR, 6)
                }
                startOfDay(startCal.timeInMillis) to endOfDay(endCal.timeInMillis)
            }
            DateFilterRange.THIS_MONTH -> {
                val startCal = (cal.clone() as Calendar).apply {
                    set(Calendar.DAY_OF_MONTH, 1)
                }
                val endCal = (cal.clone() as Calendar).apply {
                    set(Calendar.DAY_OF_MONTH, getActualMaximum(Calendar.DAY_OF_MONTH))
                }
                startOfDay(startCal.timeInMillis) to endOfDay(endCal.timeInMillis)
            }
            DateFilterRange.LAST_MONTH -> {
                val startCal = (cal.clone() as Calendar).apply {
                    add(Calendar.MONTH, -1)
                    set(Calendar.DAY_OF_MONTH, 1)
                }
                val endCal = (startCal.clone() as Calendar).apply {
                    set(Calendar.DAY_OF_MONTH, getActualMaximum(Calendar.DAY_OF_MONTH))
                }
                startOfDay(startCal.timeInMillis) to endOfDay(endCal.timeInMillis)
            }
            DateFilterRange.THIS_YEAR -> {
                val currentMonth = cal.get(Calendar.MONTH)
                val currentYear = cal.get(Calendar.YEAR)
                val startYear = if (currentMonth >= fyStart.monthIndex) currentYear else currentYear - 1
                val startCal = Calendar.getInstance().apply {
                    set(Calendar.YEAR, startYear)
                    set(Calendar.MONTH, fyStart.monthIndex)
                    set(Calendar.DAY_OF_MONTH, 1)
                }
                val endCal = (startCal.clone() as Calendar).apply {
                    add(Calendar.YEAR, 1)
                    add(Calendar.DAY_OF_YEAR, -1)
                }
                startOfDay(startCal.timeInMillis) to endOfDay(endCal.timeInMillis)
            }
            DateFilterRange.CUSTOM -> {
                val s = startOfDay(customStart ?: referenceMillis)
                val e = endOfDay(customEnd ?: referenceMillis)
                if (s <= e) s to e else e to s
            }
            DateFilterRange.ALL_TIME -> 0L to Long.MAX_VALUE / 2
        }
    }

    fun daysRemainingInMonth(referenceMillis: Long = System.currentTimeMillis()): Int {
        val cal = Calendar.getInstance().apply { timeInMillis = referenceMillis }
        val maxDay = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        val today = cal.get(Calendar.DAY_OF_MONTH)
        return (maxDay - today).coerceAtLeast(1)
    }

    fun isSameDay(a: Long, b: Long): Boolean = formatDayKey(a) == formatDayKey(b)

    fun shiftMonth(referenceMillis: Long, deltaMonths: Int): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = referenceMillis
            add(Calendar.MONTH, deltaMonths)
        }
        return cal.timeInMillis
    }
}
