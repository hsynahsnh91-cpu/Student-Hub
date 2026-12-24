package com.example.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * Formatting helpers enforcing Latin digits (0-9) consistently across all locales.
 */
object FormatUtils {
    private val LATIN_LOCALE = Locale.US

    fun formatDuration(totalMillis: Long, showHoursIfZero: Boolean = false): String {
        val totalSeconds = (totalMillis / 1000L).coerceAtLeast(0L)
        val hours = totalSeconds / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L
        return if (hours > 0L || showHoursIfZero) {
            String.format(LATIN_LOCALE, "%02d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(LATIN_LOCALE, "%02d:%02d", minutes, seconds)
        }
    }

    fun formatStopwatch(totalMillis: Long): String {
        val safe = totalMillis.coerceAtLeast(0L)
        val hours = safe / 3_600_000L
        val minutes = (safe % 3_600_000L) / 60_000L
        val seconds = (safe % 60_000L) / 1000L
        val centis = (safe % 1000L) / 10L
        return if (hours > 0L) {
            String.format(LATIN_LOCALE, "%02d:%02d:%02d.%02d", hours, minutes, seconds, centis)
        } else {
            String.format(LATIN_LOCALE, "%02d:%02d.%02d", minutes, seconds, centis)
        }
    }

    fun formatCompactDuration(totalSeconds: Long): String {
        val safe = totalSeconds.coerceAtLeast(0L)
        val hours = safe / 3600L
        val minutes = (safe % 3600L) / 60L
        val secs = safe % 60L
        return when {
            hours > 0L && minutes > 0L -> "${hours} س ${minutes} د"
            hours > 0L -> "${hours} س"
            minutes > 0L -> "${minutes} د"
            else -> "${secs} ث"
        }
    }

    fun formatHoursMinutesDecimal(totalSeconds: Long): String {
        val safe = totalSeconds.coerceAtLeast(0L)
        val hours = safe / 3600L
        val minutes = (safe % 3600L) / 60L
        return String.format(LATIN_LOCALE, "%d:%02d", hours, minutes)
    }

    fun formatDateShort(timestampMillis: Long): String {
        val sdf = SimpleDateFormat("yyyy/MM/dd", LATIN_LOCALE)
        return sdf.format(Date(timestampMillis))
    }

    fun formatTimeOfDay(timestampMillis: Long): String {
        val sdf = SimpleDateFormat("HH:mm", LATIN_LOCALE)
        return sdf.format(Date(timestampMillis))
    }

    fun formatDayMonth(timestampMillis: Long): String {
        val sdf = SimpleDateFormat("MM/dd", LATIN_LOCALE)
        return sdf.format(Date(timestampMillis))
    }

    fun dayKey(timestampMillis: Long): Long {
        val cal = Calendar.getInstance()
        cal.timeInMillis = timestampMillis
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }

    fun arabicDayInitial(dayOfWeek: Int): String = when (dayOfWeek) {
        Calendar.SATURDAY -> "س"
        Calendar.SUNDAY -> "ح"
        Calendar.MONDAY -> "ن"
        Calendar.TUESDAY -> "ث"
        Calendar.WEDNESDAY -> "ر"
        Calendar.THURSDAY -> "خ"
        Calendar.FRIDAY -> "ج"
        else -> ""
    }

    fun formatInt(value: Int): String = String.format(LATIN_LOCALE, "%d", value)

    fun formatPercent(value: Int): String = String.format(LATIN_LOCALE, "%d%%", value.coerceIn(0, 100))

    fun toLatinDigits(input: String): String {
        val sb = StringBuilder(input.length)
        for (c in input) {
            when (c) {
                in '٠'..'٩' -> sb.append(('0' + (c - '٠')))
                in '۰'..'۹' -> sb.append(('0' + (c - '۰')))
                else -> sb.append(c)
            }
        }
        return sb.toString()
    }
}
