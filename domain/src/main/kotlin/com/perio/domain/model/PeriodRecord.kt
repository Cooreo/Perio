package com.perio.domain.model

import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** Inclusive period interval. A null end date means the period is still ongoing. */
data class PeriodRecord(
    val id: Long,
    val startDate: LocalDate,
    val endDate: LocalDate? = null,
    val endIsEstimated: Boolean = false,
) {
    fun explicitDurationDays(): Int? {
        val end = endDate ?: return null
        if (end.isBefore(startDate)) return null
        return ChronoUnit.DAYS.between(startDate, end).toInt() + 1
    }

    /** Ongoing periods count through today; they are never silently truncated for display. */
    fun effectiveEndDate(today: LocalDate, defaultPeriodLength: Int): LocalDate {
        val end = endDate
        if (end != null && !end.isBefore(startDate)) return end
        return if (today.isBefore(startDate)) startDate else today
    }

    fun containsLoggedDate(date: LocalDate, today: LocalDate, defaultPeriodLength: Int): Boolean {
        val end = effectiveEndDate(today, defaultPeriodLength)
        return !date.isBefore(startDate) && !date.isAfter(end)
    }
}

/** Optional symptom-independent daily flow. Flow never participates in prediction. */
data class DayLog(val date: LocalDate, val flow: FlowLevel)

enum class FlowLevel { LIGHT, MEDIUM, HEAVY }
