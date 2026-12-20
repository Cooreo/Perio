package com.perio.domain.model

import java.time.LocalDate

/**
 * Primary display state for the signature glass bubble on the Home screen.
 */
sealed interface BubbleStatus {
    data class OnPeriod(
        val dayOfPeriod: Int,
        val daysLeft: Int,
        val predictedEndDate: LocalDate,
        val totalExpectedDays: Int,
    ) : BubbleStatus {
        val isLastDay: Boolean get() = daysLeft <= 0
    }

    data class Upcoming(
        val daysUntil: Int,
        val predictedStartDate: LocalDate,
    ) : BubbleStatus

    data class DueSoon(
        val daysUntil: Int,
        val windowStart: LocalDate,
        val windowEnd: LocalDate,
    ) : BubbleStatus

    data class Late(
        val daysLate: Int,
        val expectedStartDate: LocalDate,
    ) : BubbleStatus

    data class Irregular(
        val minDaysUntil: Int,
        val maxDaysUntil: Int,
        val windowStart: LocalDate,
        val windowEnd: LocalDate,
    ) : BubbleStatus

    data object NoData : BubbleStatus
}

data class CycleHistoryBar(
    val cycleStartDate: LocalDate,
    val lengthDays: Int,
    val isCurrent: Boolean,
)

data class CycleMetrics(
    val averageCycleLength: Int,
    val averagePeriodLength: Int,
    val variationDays: Int?,
    val cyclesLogged: Int,
    val isManualCycleLength: Boolean,
)

data class CyclePrediction(
    val status: BubbleStatus,
    val currentCycleDay: Int?,
    val averageCycleLength: Int,
    val averagePeriodLength: Int,
    val predictedNextStart: LocalDate?,
    val predictedNextEnd: LocalDate?,
    val predictedWindowStart: LocalDate?,
    val predictedWindowEnd: LocalDate?,
    val isIrregular: Boolean,
    val isCurrentlyOnPeriod: Boolean,
    val activePeriod: PeriodRecord?,
    val progress: Float,
    val metrics: CycleMetrics,
    val recentCycleBars: List<CycleHistoryBar>,
)

data class DateValidationResult(
    val isValid: Boolean,
    val message: String? = null,
)
