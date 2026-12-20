package com.perio.domain.model

import java.time.LocalDate
import java.time.temporal.ChronoUnit

/**
 * A single logged menstrual period.
 *
 * When [endDate] is null, the period was logged as started without an explicit end date yet.
 * Both [startDate] and [endDate] are inclusive calendar dates.
 */
data class PeriodRecord(
    val id: Long,
    val startDate: LocalDate,
    val endDate: LocalDate? = null,
) {
    /**
     * Returns the explicit inclusive length in days if [endDate] is present and valid,
     * otherwise null.
     */
    fun explicitDurationDays(): Int? {
        val end = endDate ?: return null
        if (end.isBefore(startDate)) return null
        return ChronoUnit.DAYS.between(startDate, end).toInt() + 1
    }

    /**
     * Effective inclusive end date used for calendar rendering and day membership checks.
     * For an open period started in the past, it caps at [startDate] + [defaultPeriodLength] - 1,
     * or at [today] if [today] is earlier while the period is still ongoing.
     */
    fun effectiveEndDate(today: LocalDate, defaultPeriodLength: Int): LocalDate {
        if (endDate != null && !endDate.isBefore(startDate)) {
            return endDate
        }
        val assumedEnd = startDate.plusDays((defaultPeriodLength.coerceIn(2, 10) - 1).toLong())
        return if (today.isBefore(startDate)) {
            startDate
        } else if (today.isBefore(assumedEnd)) {
            today
        } else {
            assumedEnd
        }
    }

    fun containsLoggedDate(date: LocalDate, today: LocalDate, defaultPeriodLength: Int): Boolean {
        val end = effectiveEndDate(today, defaultPeriodLength)
        return !date.isBefore(startDate) && !date.isAfter(end)
    }
}
