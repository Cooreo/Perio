package com.perio.domain.prediction

import com.perio.domain.model.BubbleStatus
import com.perio.domain.model.PeriodRecord
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class CyclePredictorTest {

    @Test
    fun `no data falls back to 28-day cycle and 5-day period`() {
        val today = LocalDate.of(2026, 12, 20)
        val result = CyclePredictor.predict(records = emptyList(), today = today)

        assertEquals(BubbleStatus.NoData, result.status)
        assertEquals(28, result.averageCycleLength)
        assertEquals(5, result.averagePeriodLength)
        assertNull(result.currentCycleDay)
        assertNull(result.predictedNextStart)
        assertFalse(result.isIrregular)
        assertFalse(result.isCurrentlyOnPeriod)
        assertEquals(0, result.metrics.cyclesLogged)
        assertEquals(0f, result.progress, 0.001f)
    }

    @Test
    fun `normal regular cycles compute accurate average and upcoming prediction`() {
        val today = LocalDate.of(2026, 12, 20)
        // 3 regular 29-day cycles, each 5 days long
        val records = listOf(
            PeriodRecord(1, LocalDate.of(2026, 10, 12), LocalDate.of(2026, 10, 16)),
            PeriodRecord(2, LocalDate.of(2026, 11, 10), LocalDate.of(2026, 11, 14)),
            PeriodRecord(3, LocalDate.of(2026, 12, 9), LocalDate.of(2026, 12, 13)),
        )

        val result = CyclePredictor.predict(records = records, today = today)

        assertEquals(29, result.averageCycleLength)
        assertEquals(5, result.averagePeriodLength)
        assertEquals(12, result.currentCycleDay)
        assertFalse(result.isIrregular)
        assertFalse(result.isCurrentlyOnPeriod)
        assertEquals(LocalDate.of(2027, 1, 7), result.predictedNextStart)
        assertEquals(LocalDate.of(2027, 1, 11), result.predictedNextEnd)
        assertEquals(3, result.metrics.cyclesLogged)
        assertEquals(0, result.metrics.variationDays)

        val status = result.status as BubbleStatus.Upcoming
        assertEquals(18, status.daysUntil)
        assertEquals(LocalDate.of(2027, 1, 7), status.predictedStartDate)
    }

    @Test
    fun `irregular cycles produce a range instead of a single precise day`() {
        val today = LocalDate.of(2026, 12, 18)
        // Intervals: 23, 33, 25 -> spread = 10 days (>= 5), average = 27
        val records = listOf(
            PeriodRecord(1, LocalDate.of(2026, 9, 15), LocalDate.of(2026, 9, 19)),
            PeriodRecord(2, LocalDate.of(2026, 10, 8), LocalDate.of(2026, 10, 12)),
            PeriodRecord(3, LocalDate.of(2026, 11, 10), LocalDate.of(2026, 11, 14)),
            PeriodRecord(4, LocalDate.of(2026, 12, 5), LocalDate.of(2026, 12, 9)),
        )

        val result = CyclePredictor.predict(records = records, today = today)

        assertTrue(result.isIrregular)
        assertEquals(27, result.averageCycleLength)
        assertEquals(10, result.metrics.variationDays)

        val status = result.status as BubbleStatus.Irregular
        assertTrue(status.minDaysUntil < status.maxDaysUntil)
        assertEquals(result.predictedWindowStart, status.windowStart)
        assertEquals(result.predictedWindowEnd, status.windowEnd)
    }

    @Test
    fun `mid-period setup reports OnPeriod with correct days left and last day`() {
        val today = LocalDate.of(2026, 12, 20)
        // User started period 2 days ago (Dec 18), default 5-day period -> Dec 18..22 -> 2 days left
        val records = listOf(
            PeriodRecord(1, LocalDate.of(2026, 12, 18), null),
        )

        val result = CyclePredictor.predict(records = records, today = today)

        assertTrue(result.isCurrentlyOnPeriod)
        assertEquals(3, result.currentCycleDay)
        val status = result.status as BubbleStatus.OnPeriod
        assertEquals(3, status.dayOfPeriod)
        assertEquals(2, status.daysLeft)
        assertFalse(status.isLastDay)
        assertEquals(LocalDate.of(2026, 12, 22), status.predictedEndDate)

        // Check on the last day (Dec 22)
        val lastDayResult = CyclePredictor.predict(records = records, today = LocalDate.of(2026, 12, 22))
        val lastDayStatus = lastDayResult.status as BubbleStatus.OnPeriod
        assertEquals(5, lastDayStatus.dayOfPeriod)
        assertEquals(0, lastDayStatus.daysLeft)
        assertTrue(lastDayStatus.isLastDay)
    }

    @Test
    fun `due within two days transitions to DueSoon`() {
        val records = listOf(
            PeriodRecord(1, LocalDate.of(2026, 11, 22), LocalDate.of(2026, 11, 26)),
        )
        // Default 28-day cycle -> next predicted start is Dec 20. On Dec 18, 2 days away.
        val result = CyclePredictor.predict(records = records, today = LocalDate.of(2026, 12, 18))
        val status = result.status as BubbleStatus.DueSoon
        assertEquals(2, status.daysUntil)
    }

    @Test
    fun `late period reports days late accurately`() {
        val records = listOf(
            PeriodRecord(1, LocalDate.of(2026, 11, 18), LocalDate.of(2026, 11, 22)),
        )
        // Predicted next start: Nov 18 + 28 = Dec 16. On Dec 20 -> 4 days late.
        val result = CyclePredictor.predict(records = records, today = LocalDate.of(2026, 12, 20))
        val status = result.status as BubbleStatus.Late
        assertEquals(4, status.daysLate)
        assertEquals(LocalDate.of(2026, 12, 16), status.expectedStartDate)
        assertEquals(1f, result.progress, 0.001f)
    }

    @Test
    fun `cycle and period lengths are clamped to physiological bounds`() {
        // Very short cycles (17 days) and 1-day period -> clamped to 21 and 2
        val shortRecords = listOf(
            PeriodRecord(1, LocalDate.of(2026, 10, 1), LocalDate.of(2026, 10, 1)),
            PeriodRecord(2, LocalDate.of(2026, 10, 18), LocalDate.of(2026, 10, 18)),
            PeriodRecord(3, LocalDate.of(2026, 11, 4), LocalDate.of(2026, 11, 4)),
        )
        val shortResult = CyclePredictor.predict(shortRecords, LocalDate.of(2026, 11, 10))
        assertEquals(21, shortResult.averageCycleLength)
        assertEquals(2, shortResult.averagePeriodLength)

        // Very long cycles (45 days) and 13-day period -> clamped to 35 and 10
        val longRecords = listOf(
            PeriodRecord(1, LocalDate.of(2026, 8, 1), LocalDate.of(2026, 8, 13)),
            PeriodRecord(2, LocalDate.of(2026, 9, 15), LocalDate.of(2026, 9, 27)),
            PeriodRecord(3, LocalDate.of(2026, 10, 30), LocalDate.of(2026, 11, 11)),
        )
        val longResult = CyclePredictor.predict(longRecords, LocalDate.of(2026, 11, 20))
        assertEquals(35, longResult.averageCycleLength)
        assertEquals(10, longResult.averagePeriodLength)
    }

    @Test
    fun `predictions cross month year and leap year boundaries cleanly`() {
        // Year boundary: Dec 20, 2026 + 28 days = Jan 17, 2027
        val decRecord = listOf(PeriodRecord(1, LocalDate.of(2026, 12, 20), LocalDate.of(2026, 12, 24)))
        val decPred = CyclePredictor.predict(decRecord, LocalDate.of(2026, 12, 26))
        assertEquals(LocalDate.of(2027, 1, 17), decPred.predictedNextStart)
        assertEquals(LocalDate.of(2027, 1, 21), decPred.predictedNextEnd)

        // Non-leap February: Feb 5, 2027 + 28 days = Mar 5, 2027
        val nonLeap = listOf(PeriodRecord(1, LocalDate.of(2027, 2, 5), LocalDate.of(2027, 2, 9)))
        val nonLeapPred = CyclePredictor.predict(nonLeap, LocalDate.of(2027, 2, 15))
        assertEquals(LocalDate.of(2027, 3, 5), nonLeapPred.predictedNextStart)

        // Leap year February: Feb 5, 2028 + 28 days = Mar 4, 2028
        val leap = listOf(PeriodRecord(1, LocalDate.of(2028, 2, 5), LocalDate.of(2028, 2, 9)))
        val leapPred = CyclePredictor.predict(leap, LocalDate.of(2028, 2, 15))
        assertEquals(LocalDate.of(2028, 3, 4), leapPred.predictedNextStart)
    }

    @Test
    fun `manual average cycle length overrides computed average and clamps`() {
        val records = listOf(
            PeriodRecord(1, LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 5)),
            PeriodRecord(2, LocalDate.of(2026, 11, 29), LocalDate.of(2026, 12, 3)),
        )
        val result = CyclePredictor.predict(
            records = records,
            today = LocalDate.of(2026, 12, 10),
            manualCycleLength = 32,
        )
        assertEquals(32, result.averageCycleLength)
        assertTrue(result.metrics.isManualCycleLength)
        assertEquals(LocalDate.of(2026, 12, 31), result.predictedNextStart)
    }

    @Test
    fun `period prompt triggers only inside predicted window and at most once per day`() {
        val records = listOf(
            PeriodRecord(1, LocalDate.of(2026, 11, 22), LocalDate.of(2026, 11, 26)),
        )
        val today = LocalDate.of(2026, 12, 20) // Exact predicted start
        val prediction = CyclePredictor.predict(records, today)

        assertTrue(
            CyclePredictor.shouldShowPeriodPrompt(
                prediction = prediction,
                today = today,
                promptEnabled = true,
                lastPromptDate = null,
                lastConfirmedDate = null,
            ),
        )
        // Already shown today -> false
        assertFalse(
            CyclePredictor.shouldShowPeriodPrompt(
                prediction = prediction,
                today = today,
                promptEnabled = true,
                lastPromptDate = today,
                lastConfirmedDate = null,
            ),
        )
        // Disabled in settings -> false
        assertFalse(
            CyclePredictor.shouldShowPeriodPrompt(
                prediction = prediction,
                today = today,
                promptEnabled = false,
                lastPromptDate = null,
                lastConfirmedDate = null,
            ),
        )
        // Recently confirmed -> false
        assertFalse(
            CyclePredictor.shouldShowPeriodPrompt(
                prediction = prediction,
                today = today,
                promptEnabled = true,
                lastPromptDate = null,
                lastConfirmedDate = today.minusDays(2),
            ),
        )
    }

    @Test
    fun `onboarding date validation rejects future, out-of-order, and too-close dates`() {
        val today = LocalDate.of(2026, 12, 20)

        // Valid descending dates 28 days apart
        val valid = CyclePredictor.validateOnboardingPeriods(
            listOf(
                LocalDate.of(2026, 12, 1) to LocalDate.of(2026, 12, 5),
                LocalDate.of(2026, 11, 3) to null,
                LocalDate.of(2026, 10, 6) to null,
            ),
            today,
        )
        assertTrue(valid.isValid)

        // Future date rejected
        val future = CyclePredictor.validateOnboardingPeriods(
            listOf(LocalDate.of(2026, 12, 25) to null),
            today,
        )
        assertFalse(future.isValid)
        assertNotNull(future.message)

        // Out of order rejected
        val outOfOrder = CyclePredictor.validateOnboardingPeriods(
            listOf(
                LocalDate.of(2026, 11, 1) to null,
                LocalDate.of(2026, 12, 1) to null,
            ),
            today,
        )
        assertFalse(outOfOrder.isValid)

        // Less than 15 days apart rejected
        val tooClose = CyclePredictor.validateOnboardingPeriods(
            listOf(
                LocalDate.of(2026, 12, 15) to null,
                LocalDate.of(2026, 12, 5) to null,
            ),
            today,
        )
        assertFalse(tooClose.isValid)
    }

    @Test
    fun `togglePeriodDay adds, merges, and splits intervals cleanly`() {
        val today = LocalDate.of(2026, 12, 20)
        var nextId = 10L
        val initial = listOf(
            PeriodRecord(1, LocalDate.of(2026, 12, 10), LocalDate.of(2026, 12, 12)),
        )

        // Extend by adding adjacent day Dec 13
        val extended = CyclePredictor.togglePeriodDay(initial, LocalDate.of(2026, 12, 13), today) { ++nextId }
        assertEquals(1, extended.size)
        assertEquals(LocalDate.of(2026, 12, 10), extended.first().startDate)
        assertEquals(LocalDate.of(2026, 12, 13), extended.first().endDate)

        // Split by removing middle day Dec 11
        val split = CyclePredictor.togglePeriodDay(extended, LocalDate.of(2026, 12, 11), today) { ++nextId }
        assertEquals(2, split.size)
        assertEquals(LocalDate.of(2026, 12, 10), split[0].startDate)
        assertEquals(LocalDate.of(2026, 12, 10), split[0].endDate)
        assertEquals(LocalDate.of(2026, 12, 12), split[1].startDate)
        assertEquals(LocalDate.of(2026, 12, 13), split[1].endDate)

        // Re-adding Dec 11 merges back into one record
        val merged = CyclePredictor.togglePeriodDay(split, LocalDate.of(2026, 12, 11), today) { ++nextId }
        assertEquals(1, merged.size)
        assertEquals(LocalDate.of(2026, 12, 10), merged.first().startDate)
        assertEquals(LocalDate.of(2026, 12, 13), merged.first().endDate)
    }
}
