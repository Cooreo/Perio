package com.perio.domain.prediction

import com.perio.domain.model.BubbleStatus
import com.perio.domain.model.CycleHistoryBar
import com.perio.domain.model.CycleMetrics
import com.perio.domain.model.CyclePrediction
import com.perio.domain.model.DateValidationResult
import com.perio.domain.model.PeriodRecord
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.roundToInt

/**
 * Pure Kotlin menstrual cycle prediction engine.
 *
 * All calculations are deterministic given [records], [today], and optional [manualCycleLength].
 */
object CyclePredictor {

    const val MIN_CYCLE_LENGTH = 21
    const val MAX_CYCLE_LENGTH = 35
    const val DEFAULT_CYCLE_LENGTH = 28

    const val MIN_PERIOD_LENGTH = 2
    const val MAX_PERIOD_LENGTH = 10
    const val DEFAULT_PERIOD_LENGTH = 5

    const val MIN_GAP_BETWEEN_PERIODS = 15
    const val MAX_PLAUSIBLE_CYCLE_GAP = 90
    const val IRREGULAR_SPREAD_THRESHOLD = 5
    const val DUE_SOON_THRESHOLD_DAYS = 2
    const val MAX_RECENT_CYCLES_FOR_AVERAGE = 6
    const val PROMPT_LATE_WINDOW_DAYS = 7
    const val PROMPT_RECENT_CONFIRM_COOLDOWN_DAYS = 5

    fun predict(
        records: List<PeriodRecord>,
        today: LocalDate,
        manualCycleLength: Int? = null,
    ): CyclePrediction {
        val sorted = mergePredictionRuns(
            records.filter { !it.startDate.isAfter(today) }.sortedBy { it.startDate },
            today,
        )

        val clampedManualCycle = manualCycleLength?.coerceIn(MIN_CYCLE_LENGTH, MAX_CYCLE_LENGTH)

        // Compute intervals between consecutive period starts.
        val rawIntervals = mutableListOf<Pair<LocalDate, Int>>()
        for (i in 0 until sorted.size - 1) {
            val days = ChronoUnit.DAYS.between(sorted[i].startDate, sorted[i + 1].startDate).toInt()
            if (days in MIN_GAP_BETWEEN_PERIODS..MAX_PLAUSIBLE_CYCLE_GAP) {
                rawIntervals.add(sorted[i].startDate to days)
            }
        }

        val recentIntervals = rawIntervals.takeLast(MAX_RECENT_CYCLES_FOR_AVERAGE)
        val recentLengths = recentIntervals.map { it.second }

        val computedAvgCycle = if (recentLengths.isNotEmpty()) {
            recentLengths.average().roundToInt().coerceIn(MIN_CYCLE_LENGTH, MAX_CYCLE_LENGTH)
        } else {
            DEFAULT_CYCLE_LENGTH
        }
        val averageCycleLength = clampedManualCycle ?: computedAvgCycle

        // Compute average period length from records with explicit end dates.
        val validPeriodLengths = sorted
            .filterNot { it.endIsEstimated }
            .mapNotNull { it.explicitDurationDays() }
            .filter { it in 1..15 }
            .takeLast(MAX_RECENT_CYCLES_FOR_AVERAGE)

        val averagePeriodLength = if (validPeriodLengths.isNotEmpty()) {
            validPeriodLengths.average().roundToInt().coerceIn(MIN_PERIOD_LENGTH, MAX_PERIOD_LENGTH)
        } else {
            DEFAULT_PERIOD_LENGTH
        }

        val variationDays: Int? = if (recentLengths.size >= 2) {
            (recentLengths.max() - recentLengths.min())
        } else {
            null
        }

        val isIrregular = variationDays != null && variationDays >= IRREGULAR_SPREAD_THRESHOLD

        if (sorted.isEmpty()) {
            val metrics = CycleMetrics(
                averageCycleLength = averageCycleLength,
                averagePeriodLength = averagePeriodLength,
                variationDays = null,
                cyclesLogged = 0,
                isManualCycleLength = clampedManualCycle != null,
            )
            return CyclePrediction(
                status = BubbleStatus.NoData,
                currentCycleDay = null,
                averageCycleLength = averageCycleLength,
                averagePeriodLength = averagePeriodLength,
                predictedNextStart = null,
                predictedNextEnd = null,
                predictedWindowStart = null,
                predictedWindowEnd = null,
                isIrregular = false,
                isCurrentlyOnPeriod = false,
                activePeriod = null,
                progress = 0f,
                metrics = metrics,
                recentCycleBars = emptyList(),
            )
        }

        val latest = sorted.last()
        val daysSinceLatestStart = ChronoUnit.DAYS.between(latest.startDate, today).toInt()
        val currentCycleDay = (daysSinceLatestStart + 1).coerceAtLeast(1)

        // Determine if the user is currently on a period.
        val activePeriod: PeriodRecord? = when {
            latest.endDate != null && !latest.endDate.isBefore(latest.startDate) -> {
                if (!today.isBefore(latest.startDate) && !today.isAfter(latest.endDate)) latest else null
            }
            // An open period is ongoing until the user ends it or the day-10 safety cap closes it.
            latest.endDate == null && !today.isBefore(latest.startDate) -> latest
            else -> null
        }

        val isCurrentlyOnPeriod = activePeriod != null

        // Next period prediction based on latest cycle start + averageCycleLength.
        val predictedNextStart = latest.startDate.plusDays(averageCycleLength.toLong())
        val predictedNextEnd = predictedNextStart.plusDays((averagePeriodLength - 1).toLong())

        val halfWindow = if (isIrregular && variationDays != null) {
            ((variationDays + 1) / 2).coerceIn(2, 5)
        } else {
            1
        }
        val windowStart = predictedNextStart.minusDays(halfWindow.toLong())
        val windowEnd = predictedNextStart.plusDays(halfWindow.toLong())

        val daysUntilNext = ChronoUnit.DAYS.between(today, predictedNextStart).toInt()

        val status: BubbleStatus = if (activePeriod != null) {
            val expectedEndDate = if (activePeriod.endDate != null && !activePeriod.endDate.isBefore(activePeriod.startDate)) {
                activePeriod.endDate
            } else {
                activePeriod.startDate.plusDays((averagePeriodLength - 1).toLong())
            }
            val totalExpected = (ChronoUnit.DAYS.between(activePeriod.startDate, expectedEndDate).toInt() + 1)
                .coerceAtLeast(1)
            val dayOfPeriod = (daysSinceLatestStart + 1).coerceAtLeast(1)
            val daysLeft = ChronoUnit.DAYS.between(today, expectedEndDate).toInt().coerceAtLeast(0)
            BubbleStatus.OnPeriod(
                dayOfPeriod = dayOfPeriod,
                daysLeft = daysLeft,
                predictedEndDate = expectedEndDate,
                totalExpectedDays = totalExpected,
            )
        } else {
            when {
                daysUntilNext < 0 -> BubbleStatus.Late(
                    daysLate = -daysUntilNext,
                    expectedStartDate = predictedNextStart,
                )
                daysUntilNext in 0..DUE_SOON_THRESHOLD_DAYS -> BubbleStatus.DueSoon(
                    daysUntil = daysUntilNext,
                    windowStart = windowStart,
                    windowEnd = windowEnd,
                )
                isIrregular -> {
                    val minDays = ChronoUnit.DAYS.between(today, windowStart).toInt().coerceAtLeast(0)
                    val maxDays = ChronoUnit.DAYS.between(today, windowEnd).toInt().coerceAtLeast(minDays + 1)
                    if (minDays == 0 && daysUntilNext <= DUE_SOON_THRESHOLD_DAYS) {
                        BubbleStatus.DueSoon(
                            daysUntil = daysUntilNext,
                            windowStart = windowStart,
                            windowEnd = windowEnd,
                        )
                    } else {
                        BubbleStatus.Irregular(
                            minDaysUntil = minDays,
                            maxDaysUntil = maxDays,
                            windowStart = windowStart,
                            windowEnd = windowEnd,
                        )
                    }
                }
                else -> BubbleStatus.Upcoming(
                    daysUntil = daysUntilNext,
                    predictedStartDate = predictedNextStart,
                )
            }
        }

        // Progress around the bubble ring:
        // During period -> progress through period; otherwise -> progress through cycle.
        val progress: Float = when (status) {
            is BubbleStatus.OnPeriod -> {
                (status.dayOfPeriod.toFloat() / status.totalExpectedDays.toFloat()).coerceIn(0.08f, 1f)
            }
            is BubbleStatus.Late -> 1f
            is BubbleStatus.NoData -> 0f
            else -> {
                (currentCycleDay.toFloat() / averageCycleLength.toFloat()).coerceIn(0.04f, 0.99f)
            }
        }

        // Build up to 6 cycle bars (previous completed cycles + current ongoing cycle).
        val bars = mutableListOf<CycleHistoryBar>()
        val completedToShow = rawIntervals.takeLast(5)
        for ((start, length) in completedToShow) {
            bars.add(CycleHistoryBar(cycleStartDate = start, lengthDays = length, isCurrent = false))
        }
        bars.add(
            CycleHistoryBar(
                cycleStartDate = latest.startDate,
                lengthDays = currentCycleDay.coerceAtLeast(1),
                isCurrent = true,
            ),
        )

        val metrics = CycleMetrics(
            averageCycleLength = averageCycleLength,
            averagePeriodLength = averagePeriodLength,
            variationDays = variationDays,
            cyclesLogged = sorted.size,
            isManualCycleLength = clampedManualCycle != null,
        )

        return CyclePrediction(
            status = status,
            currentCycleDay = currentCycleDay,
            averageCycleLength = averageCycleLength,
            averagePeriodLength = averagePeriodLength,
            predictedNextStart = predictedNextStart,
            predictedNextEnd = predictedNextEnd,
            predictedWindowStart = windowStart,
            predictedWindowEnd = windowEnd,
            isIrregular = isIrregular,
            isCurrentlyOnPeriod = isCurrentlyOnPeriod,
            activePeriod = activePeriod,
            progress = progress,
            metrics = metrics,
            recentCycleBars = bars.takeLast(6),
        )
    }

    /**
     * For prediction, combine bleeding runs with fewer than four blood-free days between them.
     * Stored records remain untouched so calendar editing preserves the user's exact intervals.
     */
    private fun mergePredictionRuns(records: List<PeriodRecord>, today: LocalDate): List<PeriodRecord> {
        if (records.isEmpty()) return emptyList()
        val merged = mutableListOf<PeriodRecord>()
        for (record in records) {
            val previous = merged.lastOrNull()
            val previousEnd = previous?.effectiveEndDate(today, DEFAULT_PERIOD_LENGTH)
            val nextDayAfterMergeWindow = previousEnd?.plusDays(5)
            if (previous != null && nextDayAfterMergeWindow != null && record.startDate.isBefore(nextDayAfterMergeWindow)) {
                val recordEnd = record.effectiveEndDate(today, DEFAULT_PERIOD_LENGTH)
                val end = maxOf(previousEnd, recordEnd)
                merged[merged.lastIndex] = previous.copy(
                    endDate = if (previous.endDate == null || record.endDate == null) null else end,
                    endIsEstimated = previous.endIsEstimated || record.endIsEstimated,
                )
            } else {
                merged += record
            }
        }
        return merged
    }

    /**
     * Returns true if [date] is part of any logged period in [records].
     */
    fun isDateLoggedPeriod(
        date: LocalDate,
        records: List<PeriodRecord>,
        today: LocalDate,
        averagePeriodLength: Int = DEFAULT_PERIOD_LENGTH,
    ): Boolean {
        return records.any { it.containsLoggedDate(date, today, averagePeriodLength) }
    }

    /**
     * Returns true if [date] falls inside a predicted future (or remaining active) period window.
     * Projects up to 12 future cycles so calendar browsing stays informative.
     */
    fun isDatePredictedPeriod(
        date: LocalDate,
        records: List<PeriodRecord>,
        prediction: CyclePrediction,
        today: LocalDate,
    ): Boolean {
        if (isDateLoggedPeriod(date, records, today, prediction.averagePeriodLength)) {
            return false
        }

        // If user is currently on an open period, show remaining expected days of this period as predicted.
        val active = prediction.activePeriod
        if (active != null && active.endDate == null && date.isAfter(today)) {
            val expectedEnd = active.startDate.plusDays((prediction.averagePeriodLength - 1).toLong())
            if (!date.isAfter(expectedEnd)) {
                return true
            }
        }

        val firstPredictedStart = prediction.predictedNextStart ?: return false
        if (date.isBefore(firstPredictedStart)) return false

        val cycleLen = prediction.averageCycleLength.coerceIn(MIN_CYCLE_LENGTH, MAX_CYCLE_LENGTH)
        val periodLen = prediction.averagePeriodLength.coerceIn(MIN_PERIOD_LENGTH, MAX_PERIOD_LENGTH)

        val daysFromFirst = ChronoUnit.DAYS.between(firstPredictedStart, date).toInt()
        if (daysFromFirst < 0 || daysFromFirst > cycleLen * 12) return false

        val dayInCycle = daysFromFirst % cycleLen
        return dayInCycle in 0 until periodLen
    }

    /**
     * Determines whether the "Are you on your period?" overlay should appear on launch.
     */
    fun shouldShowPeriodPrompt(
        prediction: CyclePrediction,
        today: LocalDate,
        promptEnabled: Boolean,
        lastPromptDate: LocalDate?,
        lastConfirmedDate: LocalDate?,
    ): Boolean {
        if (!promptEnabled) return false
        if (prediction.status is BubbleStatus.NoData) return false
        if (prediction.isCurrentlyOnPeriod) return false
        if (lastPromptDate == today) return false
        if (lastConfirmedDate != null) {
            val daysSinceConfirm = ChronoUnit.DAYS.between(lastConfirmedDate, today)
            if (daysSinceConfirm in 0 until PROMPT_RECENT_CONFIRM_COOLDOWN_DAYS) return false
        }

        val windowStart = prediction.predictedWindowStart ?: return false
        val predictedStart = prediction.predictedNextStart ?: return false
        val promptWindowEnd = predictedStart.plusDays(PROMPT_LATE_WINDOW_DAYS.toLong())

        return !today.isBefore(windowStart) && !today.isAfter(promptWindowEnd)
    }

    /**
     * Validates up to 3 period entries from onboarding.
     * [entries] are ordered from most recent (index 0) to oldest (index 2).
     */
    fun validateOnboardingPeriods(
        entries: List<Pair<LocalDate?, LocalDate?>>,
        today: LocalDate,
    ): DateValidationResult {
        val nonNull = entries.mapIndexedNotNull { index, pair ->
            pair.first?.let { start -> Triple(index, start, pair.second) }
        }

        for ((_, start, end) in nonNull) {
            if (start.isAfter(today)) {
                return DateValidationResult(
                    isValid = false,
                    message = "Start dates need to be today or earlier.",
                )
            }
            if (end != null) {
                if (end.isAfter(today)) {
                    return DateValidationResult(
                        isValid = false,
                        message = "End dates can't be in the future.",
                    )
                }
                if (end.isBefore(start)) {
                    return DateValidationResult(
                        isValid = false,
                        message = "End date needs to be on or after the start date.",
                    )
                }
                val duration = ChronoUnit.DAYS.between(start, end).toInt() + 1
                if (duration > 15) {
                    return DateValidationResult(
                        isValid = false,
                        message = "Please double-check that end date (over 15 days).",
                    )
                }
            }
        }

        for (i in 0 until nonNull.size - 1) {
            val newer = nonNull[i].second
            val older = nonNull[i + 1].second
            if (!newer.isAfter(older)) {
                return DateValidationResult(
                    isValid = false,
                    message = "Dates should go from most recent to oldest.",
                )
            }
            val gap = ChronoUnit.DAYS.between(older, newer).toInt()
            if (gap < MIN_GAP_BETWEEN_PERIODS) {
                return DateValidationResult(
                    isValid = false,
                    message = "Periods need to be at least $MIN_GAP_BETWEEN_PERIODS days apart.",
                )
            }
        }

        return DateValidationResult(isValid = true)
    }

    /**
     * Toggles [date] as a logged period day inside [records], cleanly merging adjacent days
     * or splitting/trimming intervals when removing a day.
     */
    fun togglePeriodDay(
        records: List<PeriodRecord>,
        date: LocalDate,
        today: LocalDate,
        averagePeriodLength: Int = DEFAULT_PERIOD_LENGTH,
        nextIdProvider: () -> Long,
    ): List<PeriodRecord> {
        if (date.isAfter(today)) return records

        val sorted = records.sortedBy { it.startDate }

        // Check if date is currently logged in any record.
        val containingIndex = sorted.indexOfFirst {
            it.containsLoggedDate(date, today, averagePeriodLength)
        }

        if (containingIndex >= 0) {
            val target = sorted[containingIndex]
            val effectiveEnd = target.effectiveEndDate(today, averagePeriodLength)
            val updated = sorted.toMutableList()
            updated.removeAt(containingIndex)

            when {
                target.startDate == effectiveEnd -> {
                    // Single day record removed completely.
                }
                date == target.startDate -> {
                    updated.add(
                        target.copy(
                            startDate = target.startDate.plusDays(1),
                            endDate = effectiveEnd,
                        ),
                    )
                }
                date == effectiveEnd -> {
                    updated.add(
                        target.copy(
                            endDate = effectiveEnd.minusDays(1),
                        ),
                    )
                }
                else -> {
                    // Split into two intervals around the removed date.
                    updated.add(target.copy(endDate = date.minusDays(1)))
                    updated.add(
                        PeriodRecord(
                            id = nextIdProvider(),
                            startDate = date.plusDays(1),
                            endDate = effectiveEnd,
                        ),
                    )
                }
            }
            return updated.sortedBy { it.startDate }
        }

        // Otherwise add [date], merging with any immediately adjacent periods.
        val before = sorted.find {
            it.effectiveEndDate(today, averagePeriodLength).plusDays(1) == date
        }
        val after = sorted.find { it.startDate.minusDays(1) == date }

        val updated = sorted.toMutableList()
        when {
            before != null && after != null -> {
                updated.remove(before)
                updated.remove(after)
                val mergedEnd = if (after.endDate == null && after.startDate == today) null
                else after.effectiveEndDate(today, averagePeriodLength)
                updated.add(before.copy(endDate = mergedEnd))
            }
            before != null -> {
                updated.remove(before)
                val newEnd = if (date == today && before.endDate == null) null else date
                updated.add(before.copy(endDate = newEnd))
            }
            after != null -> {
                updated.remove(after)
                updated.add(after.copy(startDate = date))
            }
            else -> {
                updated.add(
                    PeriodRecord(
                        id = nextIdProvider(),
                        startDate = date,
                        endDate = if (date == today) null else date,
                    ),
                )
            }
        }
        return updated.sortedBy { it.startDate }
    }
}
