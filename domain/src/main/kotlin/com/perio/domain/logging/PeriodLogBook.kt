package com.perio.domain.logging

import com.perio.domain.model.PeriodRecord
import java.time.Clock
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** A reversible edit result suitable for a one-step Undo action. */
data class PeriodEdit(val records: List<PeriodRecord>, val previous: List<PeriodRecord>) {
    fun undo(): List<PeriodRecord> = previous
}

/**
 * Pure period interval operations. Supply a [Clock] so today-sensitive behavior is deterministic
 * in tests. IDs are supplied by the caller; this layer has no storage or platform dependencies.
 */
class PeriodLogBook(private val clock: Clock, private val averagePeriodLength: Int = 5) {
    private val maxPeriodLength = 10

    fun startPeriod(records: List<PeriodRecord>, date: LocalDate, nextId: () -> Long): PeriodEdit {
        val before = records.sortedBy { it.startDate }
        require(!date.isAfter(today())) { "A period cannot start in the future." }
        val containing = before.firstOrNull { it.containsLoggedDate(date, today(), averagePeriodLength) }
        if (containing != null) {
            val reopened = before.map { if (it.id == containing.id) it.copy(endDate = null, endIsEstimated = false) else it }
            return edit(reconcile(reopened), before)
        }
        val result = toggleInto(before, date, nextId)
        val active = result.indexOfFirst { it.startDate == date }
        val open = if (active >= 0) result.mapIndexed { index, record ->
            if (index == active) record.copy(endDate = null, endIsEstimated = false) else record
        } else result
        return edit(reconcile(open), before)
    }

    fun endPeriod(records: List<PeriodRecord>, date: LocalDate): PeriodEdit {
        val before = records.sortedBy { it.startDate }
        require(!date.isAfter(today())) { "A period cannot end in the future." }
        val idx = before.indexOfLast { it.startDate <= date && it.endDate == null }
        if (idx < 0) return edit(before, before)
        val updated = before.toMutableList()
        val item = updated[idx]
        val end = date.coerceAtMost(today()).coerceAtLeast(item.startDate)
        updated[idx] = item.copy(endDate = end, endIsEstimated = false)
        return edit(reconcile(updated), before)
    }

    fun togglePeriodDay(records: List<PeriodRecord>, date: LocalDate, nextId: () -> Long): PeriodEdit {
        val before = records.sortedBy { it.startDate }
        if (date.isAfter(today())) return edit(before, before)
        val matching = before.firstOrNull { it.containsLoggedDate(date, today(), averagePeriodLength) }
        val changed = if (matching == null) toggleInto(before, date, nextId) else {
            val all = before.toMutableList()
            all.remove(matching)
            val end = matching.effectiveEndDate(today(), averagePeriodLength)
            when {
                date == matching.startDate && date == end -> Unit
                date == matching.startDate -> all += matching.copy(startDate = date.plusDays(1), endDate = end, endIsEstimated = false)
                date == end -> all += matching.copy(endDate = end.minusDays(1), endIsEstimated = false)
                else -> {
                    all += matching.copy(endDate = date.minusDays(1), endIsEstimated = false)
                    all += PeriodRecord(nextId(), date.plusDays(1), end, false)
                }
            }
            all
        }
        return edit(reconcile(changed), before)
    }

    /** Paints every date in the inclusive range as a period day, merging adjacent intervals. */
    fun paintRange(records: List<PeriodRecord>, from: LocalDate, to: LocalDate, nextId: () -> Long): PeriodEdit {
        val before = records.sortedBy { it.startDate }
        val first = minOf(from, to)
        val last = minOf(maxOf(from, to), today())
        if (last.isBefore(first)) return edit(before, before)
        var result = before
        var day = first
        while (!day.isAfter(last)) {
            if (result.none { it.containsLoggedDate(day, today(), averagePeriodLength) }) {
                result = toggleInto(result, day, nextId)
            }
            day = day.plusDays(1)
        }
        return edit(reconcile(result), before)
    }

    /** Keeps an open period through today, asking the app layer to surface an edit notice if closed. */
    fun applyCheckIn(records: List<PeriodRecord>, continued: Boolean?, endedOn: LocalDate? = null): PeriodEdit {
        val before = records.sortedBy { it.startDate }
        val active = before.lastOrNull { it.endDate == null && !it.startDate.isAfter(today()) }
            ?: return edit(before, before)
        val updated = when {
            endedOn != null -> before.map { if (it.id == active.id) it.copy(endDate = endedOn.coerceAtLeast(active.startDate).coerceAtMost(today()), endIsEstimated = false) else it }
            continued == true -> before
            continued == false -> before.map { if (it.id == active.id) it.copy(endDate = today(), endIsEstimated = false) else it }
            else -> before
        }
        return edit(reconcile(updated), before)
    }

    /** Auto-closes an open run once it exceeds day 10, using the clamped average estimate. */
    fun reconcile(records: List<PeriodRecord>): List<PeriodRecord> {
        val today = today()
        val normalized = records.map { record ->
            val elapsed = ChronoUnit.DAYS.between(record.startDate, today).toInt() + 1
            if (record.endDate == null && elapsed > maxPeriodLength) {
                val estimateLength = averagePeriodLength.coerceIn(2, maxPeriodLength)
                record.copy(endDate = record.startDate.plusDays((estimateLength - 1).toLong()), endIsEstimated = true)
            } else record
        }.sortedBy { it.startDate }
        return mergeTouching(normalized, today)
    }

    fun today(): LocalDate = LocalDate.now(clock)

    private fun toggleInto(records: List<PeriodRecord>, date: LocalDate, nextId: () -> Long): List<PeriodRecord> {
        val merged = records.toMutableList()
        val adjacent = merged.filter { record ->
            val end = record.effectiveEndDate(today(), averagePeriodLength)
            !date.isBefore(record.startDate.minusDays(1)) && !date.isAfter(end.plusDays(1))
        }
        if (adjacent.isEmpty()) {
            merged += PeriodRecord(nextId(), date, if (date == today()) null else date)
            return merged
        }
        val start = minOf(date, adjacent.minOf { it.startDate })
        val end = maxOf(date, adjacent.maxOf { it.effectiveEndDate(today(), averagePeriodLength) })
        val keepId = adjacent.minBy { it.startDate }.id
        merged.removeAll(adjacent.toSet())
        val isOngoing = date == today() && (adjacent.any { it.endDate == null } || date >= adjacent.maxOf { it.effectiveEndDate(today(), averagePeriodLength) })
        merged += PeriodRecord(keepId, start, if (isOngoing) null else end)
        return merged
    }

    private fun mergeTouching(records: List<PeriodRecord>, today: LocalDate): List<PeriodRecord> {
        if (records.isEmpty()) return emptyList()
        val merged = mutableListOf<PeriodRecord>()
        for (record in records.sortedBy { it.startDate }) {
            val previous = merged.lastOrNull()
            if (previous != null && !record.startDate.isAfter(previous.effectiveEndDate(today, averagePeriodLength).plusDays(1))) {
                val isOngoing = previous.endDate == null || record.endDate == null
                val end = maxOf(previous.effectiveEndDate(today, averagePeriodLength), record.effectiveEndDate(today, averagePeriodLength))
                merged[merged.lastIndex] = previous.copy(endDate = if (isOngoing) null else end, endIsEstimated = previous.endIsEstimated || record.endIsEstimated)
            } else merged += record
        }
        return merged
    }

    private fun edit(records: List<PeriodRecord>, before: List<PeriodRecord>) = PeriodEdit(records.sortedBy { it.startDate }, before)
}
