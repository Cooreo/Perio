package com.perio.app.data

import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

object DateFormatters {
    private val fullDayFormatter = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.getDefault())
    private val shortDayFormatter = DateTimeFormatter.ofPattern("d MMM", Locale.getDefault())
    private val monthYearFormatter = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault())
    private val shortMonthFormatter = DateTimeFormatter.ofPattern("MMM", Locale.getDefault())
    private val weekdayDateFormatter = DateTimeFormatter.ofPattern("EEE d MMM", Locale.getDefault())

    fun formatFullDate(date: LocalDate): String = date.format(fullDayFormatter)

    fun formatShortDate(date: LocalDate): String = date.format(shortDayFormatter)

    fun formatWeekdayDate(date: LocalDate): String = date.format(weekdayDateFormatter)

    fun formatMonthYear(yearMonth: YearMonth): String = yearMonth.format(monthYearFormatter)

    fun formatShortMonth(date: LocalDate): String = date.format(shortMonthFormatter)

    /**
     * Formats a window range calmly, e.g. "15 to 17 Jan" or "30 Dec to 2 Jan".
     */
    fun formatDateRange(start: LocalDate, end: LocalDate): String {
        return if (start == end) {
            formatShortDate(start)
        } else if (start.month == end.month && start.year == end.year) {
            "${start.dayOfMonth} to ${end.dayOfMonth} ${formatShortMonth(end)}"
        } else {
            "${formatShortDate(start)} to ${formatShortDate(end)}"
        }
    }

    /**
     * Compact range for inside the bubble pager, e.g. "15–17" with caption "Jan".
     */
    fun formatBubbleRangeParts(start: LocalDate, end: LocalDate): Pair<String, String> {
        return if (start.month == end.month) {
            "${start.dayOfMonth}–${end.dayOfMonth}" to formatShortMonth(end)
        } else {
            "${start.dayOfMonth} ${formatShortMonth(start)}" to "to ${end.dayOfMonth} ${formatShortMonth(end)}"
        }
    }
}
