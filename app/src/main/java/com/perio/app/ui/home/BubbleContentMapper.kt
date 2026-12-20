package com.perio.app.ui.home

import com.perio.app.data.DateFormatters
import com.perio.app.ui.components.BubbleContent
import com.perio.domain.model.BubbleStatus
import com.perio.domain.model.CyclePrediction

object BubbleContentMapper {

    fun primaryBubbleContent(prediction: CyclePrediction): BubbleContent = when (val status = prediction.status) {
        is BubbleStatus.OnPeriod -> {
            if (status.isLastDay) {
                BubbleContent(
                    label = "Your period",
                    primaryValue = "Last day",
                    caption = "Day ${status.dayOfPeriod} of ${status.totalExpectedDays}",
                    numericCountTarget = null,
                )
            } else {
                BubbleContent(
                    label = "Your period",
                    primaryValue = status.daysLeft.toString(),
                    caption = if (status.daysLeft == 1) "day left" else "days left",
                    numericCountTarget = status.daysLeft,
                )
            }
        }

        is BubbleStatus.Upcoming -> BubbleContent(
            label = "Next period",
            primaryValue = status.daysUntil.toString(),
            caption = if (status.daysUntil == 1) "day to go" else "days to go",
            numericCountTarget = status.daysUntil,
        )

        is BubbleStatus.DueSoon -> {
            val rangeText = DateFormatters.formatDateRange(status.windowStart, status.windowEnd)
            if (status.daysUntil == 0) {
                BubbleContent(
                    label = "Any day now",
                    primaryValue = "Today",
                    caption = rangeText,
                    numericCountTarget = null,
                )
            } else {
                BubbleContent(
                    label = "Any day now",
                    primaryValue = status.daysUntil.toString(),
                    caption = if (status.daysUntil == 1) "day to go" else "days to go",
                    numericCountTarget = status.daysUntil,
                )
            }
        }

        is BubbleStatus.Late -> BubbleContent(
            label = "Period expected",
            primaryValue = status.daysLate.toString(),
            caption = if (status.daysLate == 1) "day late" else "days late",
            numericCountTarget = status.daysLate,
        )

        is BubbleStatus.Irregular -> BubbleContent(
            label = "Next period",
            primaryValue = "${status.minDaysUntil} to ${status.maxDaysUntil}",
            caption = "days to go",
            numericCountTarget = null,
        )

        is BubbleStatus.NoData -> BubbleContent(
            label = "Your cycle",
            primaryValue = prediction.averageCycleLength.toString(),
            caption = "day average",
            numericCountTarget = prediction.averageCycleLength,
        )
    }

    fun cycleDayBubbleContent(prediction: CyclePrediction): BubbleContent {
        val day = prediction.currentCycleDay
        return if (day != null) {
            BubbleContent(
                label = "Cycle day",
                primaryValue = day.toString(),
                caption = "of about ${prediction.averageCycleLength}",
                numericCountTarget = day,
            )
        } else {
            BubbleContent(
                label = "Cycle day",
                primaryValue = "–",
                caption = "Log a period to start",
                numericCountTarget = null,
            )
        }
    }

    fun windowBubbleContent(prediction: CyclePrediction): BubbleContent {
        val winStart = prediction.predictedWindowStart
        val winEnd = prediction.predictedWindowEnd
        return if (winStart != null && winEnd != null) {
            val (main, sub) = DateFormatters.formatBubbleRangeParts(winStart, winEnd)
            BubbleContent(
                label = "Predicted window",
                primaryValue = main,
                caption = sub,
                numericCountTarget = null,
            )
        } else {
            BubbleContent(
                label = "Predicted window",
                primaryValue = "–",
                caption = "Appears after first log",
                numericCountTarget = null,
            )
        }
    }

    fun greetingSubline(prediction: CyclePrediction): String = when (prediction.status) {
        is BubbleStatus.OnPeriod -> "Take it easy today."
        is BubbleStatus.DueSoon -> "Your next period may start soon."
        is BubbleStatus.Late -> "A little later than usual."
        is BubbleStatus.Irregular -> "Predictions adapt as you log."
        is BubbleStatus.Upcoming -> "Everything looks on track."
        is BubbleStatus.NoData -> "Log your first period whenever you're ready."
    }

    fun nextPeriodRowDetail(prediction: CyclePrediction): String {
        val winStart = prediction.predictedWindowStart
        val winEnd = prediction.predictedWindowEnd
        val range = if (winStart != null && winEnd != null) {
            DateFormatters.formatDateRange(winStart, winEnd)
        } else {
            null
        }
        return when (val status = prediction.status) {
            is BubbleStatus.OnPeriod -> {
                val days = prediction.predictedNextStart?.let {
                    java.time.temporal.ChronoUnit.DAYS.between(
                        prediction.activePeriod?.startDate ?: it,
                        it,
                    ).toInt()
                }
                val remaining = prediction.averageCycleLength - (prediction.currentCycleDay ?: 1) + 1
                if (range != null && remaining > 0) {
                    "in $remaining days, $range"
                } else if (days != null && range != null) {
                    range
                } else {
                    "Tracking your cycle"
                }
            }
            is BubbleStatus.Upcoming -> {
                val unit = if (status.daysUntil == 1) "day" else "days"
                if (range != null) "in ${status.daysUntil} $unit, $range" else "in ${status.daysUntil} $unit"
            }
            is BubbleStatus.DueSoon -> {
                if (range != null) "any day now, $range" else "expected any day now"
            }
            is BubbleStatus.Late -> {
                val unit = if (status.daysLate == 1) "day" else "days"
                "${status.daysLate} $unit late"
            }
            is BubbleStatus.Irregular -> {
                if (range != null) {
                    "in ${status.minDaysUntil} to ${status.maxDaysUntil} days, $range"
                } else {
                    "in ${status.minDaysUntil} to ${status.maxDaysUntil} days"
                }
            }
            is BubbleStatus.NoData -> "Log a period start to begin predicting"
        }
    }

    fun predictedEndRowDetail(prediction: CyclePrediction): String? {
        val status = prediction.status as? BubbleStatus.OnPeriod ?: return null
        val endLabel = DateFormatters.formatShortDate(status.predictedEndDate)
        return when {
            status.isLastDay -> "expected today, $endLabel"
            status.daysLeft == 1 -> "in 1 day, $endLabel"
            else -> "in ${status.daysLeft} days, $endLabel"
        }
    }
}
