package com.example.model

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

/**
 * Lightweight local calendar date (API 24+ compatible without core library desugaring).
 * Month is 1-based (1 = January, 12 = December).
 */
data class CampusDate(
    val year: Int,
    val month: Int,
    val day: Int
) : Comparable<CampusDate> {

    override fun compareTo(other: CampusDate): Int {
        return compareValuesBy(this, other, CampusDate::year, CampusDate::month, CampusDate::day)
    }

    fun toKey(): String {
        return String.format(Locale.US, "%04d-%02d-%02d", year, month, day)
    }

    fun toCalendar(timeZone: TimeZone = TimeZone.getDefault()): Calendar {
        return Calendar.getInstance(timeZone).apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month - 1)
            set(Calendar.DAY_OF_MONTH, day)
            set(Calendar.HOUR_OF_DAY, 12)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
    }

    fun minusDays(days: Int, timeZone: TimeZone = TimeZone.getDefault()): CampusDate {
        val cal = toCalendar(timeZone)
        cal.add(Calendar.DAY_OF_YEAR, -days)
        return fromCalendar(cal)
    }

    fun lastSevenDaysEndingHere(timeZone: TimeZone = TimeZone.getDefault()): List<CampusDate> {
        return (6 downTo 0).map { offset -> minusDays(offset, timeZone) }
    }

    fun formatFullDate(
        locale: Locale = Locale.getDefault(),
        timeZone: TimeZone = TimeZone.getDefault()
    ): String {
        val formatter = SimpleDateFormat("EEEE, MMM d", locale).apply {
            this.timeZone = timeZone
        }
        return formatter.format(toCalendar(timeZone).time)
    }

    fun formatShortDayName(
        locale: Locale = Locale.getDefault(),
        timeZone: TimeZone = TimeZone.getDefault()
    ): String {
        val formatter = SimpleDateFormat("EEE", locale).apply {
            this.timeZone = timeZone
        }
        return formatter.format(toCalendar(timeZone).time)
    }

    fun formatShortMonthDay(
        locale: Locale = Locale.getDefault(),
        timeZone: TimeZone = TimeZone.getDefault()
    ): String {
        val formatter = SimpleDateFormat("MMM d", locale).apply {
            this.timeZone = timeZone
        }
        return formatter.format(toCalendar(timeZone).time)
    }

    companion object {
        fun today(timeZone: TimeZone = TimeZone.getDefault()): CampusDate {
            return fromCalendar(Calendar.getInstance(timeZone))
        }

        fun fromCalendar(calendar: Calendar): CampusDate {
            return CampusDate(
                year = calendar.get(Calendar.YEAR),
                month = calendar.get(Calendar.MONTH) + 1,
                day = calendar.get(Calendar.DAY_OF_MONTH)
            )
        }

        fun fromKey(key: String): CampusDate? {
            val parts = key.split("-")
            if (parts.size != 3) return null
            val year = parts[0].toIntOrNull() ?: return null
            val month = parts[1].toIntOrNull() ?: return null
            val day = parts[2].toIntOrNull() ?: return null
            if (year < 1970 || month !in 1..12 || day !in 1..31) return null
            return CampusDate(year, month, day)
        }

        /**
         * Returns milliseconds until just after the next local midnight so scheduled refreshes
         * reliably land on the new calendar date.
         */
        fun millisUntilNextMidnight(
            timeZone: TimeZone = TimeZone.getDefault(),
            nowMillis: Long = System.currentTimeMillis()
        ): Long {
            val nextMidnight = Calendar.getInstance(timeZone).apply {
                timeInMillis = nowMillis
                add(Calendar.DAY_OF_YEAR, 1)
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 500)
            }
            return (nextMidnight.timeInMillis - nowMillis).coerceAtLeast(1_000L)
        }
    }
}
