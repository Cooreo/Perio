package com.perio.domain.logging

import com.perio.domain.model.PeriodRecord
import com.perio.domain.prediction.CyclePredictor
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PeriodLogBookTest {
    private val today = LocalDate.parse("2026-12-20")
    private val clock = Clock.fixed(Instant.parse("2026-12-20T12:00:00Z"), ZoneOffset.UTC)
    private val book = PeriodLogBook(clock, averagePeriodLength = 5)
    private var id = 1L
    private fun nextId() = id++

    @Test fun startTodayAndAutomaticallyContinueAcrossDays() {
        val started = book.startPeriod(emptyList(), today, ::nextId).records.single()
        assertEquals(today, started.startDate)
        assertNull(started.endDate)
        val tomorrow = book.copyAt(today.plusDays(2)).reconcile(listOf(started))
        assertNull(tomorrow.single().endDate)
        assertTrue(tomorrow.single().containsLoggedDate(today.plusDays(2), today.plusDays(2), 5))
    }

    @Test fun endTodayYesterdayAndPastDates() {
        for (end in listOf(today, today.minusDays(1), today.minusDays(3))) {
            val start = end.minusDays(4)
            val result = book.endPeriod(listOf(PeriodRecord(1, start)), end)
            assertEquals(end, result.records.single().endDate)
            assertFalse(result.records.single().endIsEstimated)
        }
    }

    @Test fun autoClosesAfterDayTenWithEstimatedEnd() {
        val oldStart = today.minusDays(10)
        val closed = book.reconcile(listOf(PeriodRecord(1, oldStart))).single()
        assertEquals(oldStart.plusDays(4), closed.endDate)
        assertTrue(closed.endIsEstimated)
    }

    @Test fun closedAppReopenDoesNotDiscardOngoingDays() {
        val open = PeriodRecord(1, today.minusDays(4))
        val reopened = book.applyCheckIn(listOf(open), continued = true).records.single()
        assertNull(reopened.endDate)
        assertTrue(reopened.containsLoggedDate(today, today, 5))
    }

    @Test fun togglingMiddleDaySplitsInterval() {
        val period = PeriodRecord(1, today.minusDays(4), today)
        val result = book.togglePeriodDay(listOf(period), today.minusDays(2), ::nextId).records
        assertEquals(2, result.size)
        assertEquals(today.minusDays(3), result[0].endDate)
        assertEquals(today.minusDays(1), result[1].startDate)
    }

    @Test fun togglingAdjacentDayExtendsAndMergesTouchingPeriods() {
        val prior = PeriodRecord(1, today.minusDays(2), today.minusDays(1))
        val extended = book.togglePeriodDay(listOf(prior), today, ::nextId).records.single()
        assertEquals(prior.startDate, extended.startDate)
        assertNull(extended.endDate)
        val joined = book.reconcile(listOf(
            PeriodRecord(2, today.minusDays(5), today.minusDays(3)),
            PeriodRecord(3, today.minusDays(2), today.minusDays(1)),
        ))
        assertEquals(1, joined.size)
    }

    @Test fun undoRestoresExactPriorList() {
        val original = listOf(PeriodRecord(1, today.minusDays(2), today.minusDays(1)))
        val edit = book.togglePeriodDay(original, today, ::nextId)
        assertEquals(original, edit.undo())
    }

    @Test fun predictionMergesRunsWithFewerThanFourBloodFreeDays() {
        val first = PeriodRecord(1, today.minusDays(50), today.minusDays(48))
        val second = PeriodRecord(2, today.minusDays(45), today.minusDays(43)) // one clear day
        val prediction = CyclePredictor.predict(listOf(first, second), today)
        assertEquals(1, prediction.metrics.cyclesLogged)
    }

    @Test fun ongoingPeriodProvidesEstimatedEndAndRemainsActivePastAverage() {
        val start = today.minusDays(6)
        val prediction = CyclePredictor.predict(listOf(PeriodRecord(1, start)), today)
        assertTrue(prediction.isCurrentlyOnPeriod)
        assertEquals(start.plusDays(4), (prediction.status as com.perio.domain.model.BubbleStatus.OnPeriod).predictedEndDate)
        assertEquals(7, (prediction.status as com.perio.domain.model.BubbleStatus.OnPeriod).dayOfPeriod)
    }

    private fun PeriodLogBook.copyAt(date: LocalDate) = PeriodLogBook(
        Clock.fixed(date.atTime(12, 0).toInstant(ZoneOffset.UTC), ZoneOffset.UTC), 5,
    )
}
