package com.example.domain

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Lightweight, API 24+ safe local calendar date representation.
 * Uses pure Gregorian epoch-day arithmetic so calendar navigation and Room
 * storage remain timezone-stable and never require java.time desugaring.
 */
data class CalendarDate(
    val year: Int,
    val month: Int, // 1..12
    val day: Int    // 1..31
) : Comparable<CalendarDate> {

    fun toEpochDay(): Long {
        val cal = utcCalendar(year, month, day)
        return cal.timeInMillis / MILLIS_PER_DAY
    }

    fun toUtcMillis(): Long = toEpochDay() * MILLIS_PER_DAY

    fun plusDays(days: Int): CalendarDate = fromEpochDay(toEpochDay() + days)

    fun plusMonths(deltaMonths: Int): CalendarDate {
        val cal = utcCalendar(year, month, 1)
        cal.add(Calendar.MONTH, deltaMonths)
        val newYear = cal.get(Calendar.YEAR)
        val newMonth = cal.get(Calendar.MONTH) + 1
        val maxDay = daysInMonth(newYear, newMonth)
        return CalendarDate(newYear, newMonth, day.coerceAtMost(maxDay))
    }

    /** 0 = Sunday, 1 = Monday, ..., 6 = Saturday */
    fun dayOfWeekIndex(): Int {
        val cal = utcCalendar(year, month, day)
        return cal.get(Calendar.DAY_OF_WEEK) - Calendar.SUNDAY
    }

    fun firstOfMonth(): CalendarDate = CalendarDate(year, month, 1)

    fun daysInCurrentMonth(): Int = daysInMonth(year, month)

    fun formatMonthYear(): String {
        val monthName = MONTH_FULL_NAMES[(month - 1).coerceIn(0, 11)]
        return "$monthName $year"
    }

    fun formatShort(): String {
        val monthShort = MONTH_SHORT_NAMES[(month - 1).coerceIn(0, 11)]
        return "$monthShort $day"
    }

    fun formatWithWeekday(): String {
        val weekday = WEEKDAY_SHORT_NAMES[dayOfWeekIndex().coerceIn(0, 6)]
        val monthShort = MONTH_SHORT_NAMES[(month - 1).coerceIn(0, 11)]
        return "$weekday, $monthShort $day"
    }

    fun formatRelative(today: CalendarDate = today()): String {
        val diff = toEpochDay() - today.toEpochDay()
        return when (diff) {
            -1L -> "Yesterday"
            0L -> "Today"
            1L -> "Tomorrow"
            in 2L..6L -> WEEKDAY_FULL_NAMES[dayOfWeekIndex().coerceIn(0, 6)]
            else -> if (year == today.year) formatShort() else "${formatShort()}, $year"
        }
    }

    override fun compareTo(other: CalendarDate): Int =
        toEpochDay().compareTo(other.toEpochDay())

    companion object {
        private const val MILLIS_PER_DAY = 86_400_000L

        private val MONTH_FULL_NAMES = listOf(
            "January", "February", "March", "April", "May", "June",
            "July", "August", "September", "October", "November", "December"
        )

        private val MONTH_SHORT_NAMES = listOf(
            "Jan", "Feb", "Mar", "Apr", "May", "Jun",
            "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"
        )

        private val WEEKDAY_SHORT_NAMES = listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")
        private val WEEKDAY_FULL_NAMES = listOf(
            "Sunday", "Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday"
        )

        fun today(): CalendarDate {
            val cal = Calendar.getInstance()
            return CalendarDate(
                year = cal.get(Calendar.YEAR),
                month = cal.get(Calendar.MONTH) + 1,
                day = cal.get(Calendar.DAY_OF_MONTH)
            )
        }

        fun fromEpochDay(epochDay: Long): CalendarDate {
            val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                clear()
                timeInMillis = epochDay * MILLIS_PER_DAY
            }
            return CalendarDate(
                year = cal.get(Calendar.YEAR),
                month = cal.get(Calendar.MONTH) + 1,
                day = cal.get(Calendar.DAY_OF_MONTH)
            )
        }

        fun fromUtcMillis(utcMillis: Long): CalendarDate {
            val epochDay = Math.floorDiv(utcMillis, MILLIS_PER_DAY)
            return fromEpochDay(epochDay)
        }

        fun daysInMonth(year: Int, month: Int): Int {
            val cal = utcCalendar(year, month, 1)
            return cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        }

        fun greetingForCurrentHour(): String {
            val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
            return when (hour) {
                in 5..11 -> "Good morning"
                in 12..16 -> "Good afternoon"
                in 17..21 -> "Good evening"
                else -> "Night focus"
            }
        }

        fun formatTimestampShort(millis: Long): String {
            val fmt = SimpleDateFormat("MMM d, h:mm a", Locale.getDefault())
            return fmt.format(Date(millis))
        }

        private fun utcCalendar(year: Int, month: Int, day: Int): Calendar {
            return Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                clear()
                set(year, month - 1, day, 0, 0, 0)
                set(Calendar.MILLISECOND, 0)
            }
        }
    }
}
