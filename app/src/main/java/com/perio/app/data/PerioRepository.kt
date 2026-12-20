package com.perio.app.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.perio.app.ui.theme.ThemeMode
import com.perio.domain.model.PeriodRecord
import com.perio.domain.prediction.CyclePredictor
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

private val Context.perioDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "perio_local_store",
)

data class StoredAppState(
    val isLoaded: Boolean = false,
    val onboardingCompleted: Boolean = false,
    val userName: String = "",
    val records: List<PeriodRecord> = emptyList(),
    val manualCycleLength: Int? = null,
    val periodPromptEnabled: Boolean = true,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val lastPromptDate: LocalDate? = null,
    val lastConfirmedDate: LocalDate? = null,
    val lastUpdateCheckEpochDay: Long? = null,
)

/**
 * Local-only DataStore repository. No accounts, no network sync, no analytics.
 */
class PerioRepository(private val context: Context) {

    private object Keys {
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val USER_NAME = stringPreferencesKey("user_name")
        val PERIOD_RECORDS_JSON = stringPreferencesKey("period_records_json")
        val NEXT_RECORD_ID = longPreferencesKey("next_record_id")
        val MANUAL_CYCLE_LENGTH = intPreferencesKey("manual_cycle_length")
        val PERIOD_PROMPT_ENABLED = booleanPreferencesKey("period_prompt_enabled")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val LAST_PROMPT_DATE = stringPreferencesKey("last_prompt_date")
        val LAST_CONFIRMED_DATE = stringPreferencesKey("last_confirmed_date")
        val LAST_UPDATE_CHECK_DAY = longPreferencesKey("last_update_check_day")
    }

    val stateFlow: Flow<StoredAppState> = context.perioDataStore.data.map { prefs ->
        StoredAppState(
            isLoaded = true,
            onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
            userName = prefs[Keys.USER_NAME] ?: "",
            records = decodeRecords(prefs[Keys.PERIOD_RECORDS_JSON]),
            manualCycleLength = prefs[Keys.MANUAL_CYCLE_LENGTH],
            periodPromptEnabled = prefs[Keys.PERIOD_PROMPT_ENABLED] ?: true,
            themeMode = ThemeMode.fromKey(prefs[Keys.THEME_MODE]),
            lastPromptDate = prefs[Keys.LAST_PROMPT_DATE]?.let(::parseIsoDateOrNull),
            lastConfirmedDate = prefs[Keys.LAST_CONFIRMED_DATE]?.let(::parseIsoDateOrNull),
            lastUpdateCheckEpochDay = prefs[Keys.LAST_UPDATE_CHECK_DAY],
        )
    }

    suspend fun completeOnboarding(
        userName: String,
        pastPeriods: List<Pair<LocalDate, LocalDate?>>,
        activePeriodStart: LocalDate?,
        today: LocalDate,
    ) {
        context.perioDataStore.edit { prefs ->
            var nextId = prefs[Keys.NEXT_RECORD_ID] ?: 1L
            val all = mutableListOf<PeriodRecord>()

            for ((start, end) in pastPeriods) {
                // Skip duplicate if user also selected this exact date as currently active
                if (activePeriodStart != null && start == activePeriodStart) continue
                all.add(PeriodRecord(id = nextId++, startDate = start, endDate = end))
            }

            if (activePeriodStart != null) {
                // Remove any overlapping past record that overlaps the active start
                all.removeAll { !activePeriodStart.isAfter(it.effectiveEndDate(today, 5)) && !activePeriodStart.isBefore(it.startDate) }
                all.add(PeriodRecord(id = nextId++, startDate = activePeriodStart, endDate = null))
                prefs[Keys.LAST_CONFIRMED_DATE] = today.toString()
            }

            val sorted = all.sortedBy { it.startDate }
            prefs[Keys.ONBOARDING_COMPLETED] = true
            prefs[Keys.USER_NAME] = userName.trim()
            prefs[Keys.PERIOD_RECORDS_JSON] = encodeRecords(sorted)
            prefs[Keys.NEXT_RECORD_ID] = nextId
        }
    }

    suspend fun skipOnboardingWithDefaults() {
        context.perioDataStore.edit { prefs ->
            prefs[Keys.ONBOARDING_COMPLETED] = true
        }
    }

    suspend fun logPeriodStart(startDate: LocalDate, today: LocalDate) {
        context.perioDataStore.edit { prefs ->
            val current = decodeRecords(prefs[Keys.PERIOD_RECORDS_JSON]).toMutableList()
            var nextId = prefs[Keys.NEXT_RECORD_ID] ?: (current.maxOfOrNull { it.id }?.plus(1L) ?: 1L)

            // If an existing record already starts on startDate, reopen it if needed.
            val existingIdx = current.indexOfFirst { it.startDate == startDate }
            if (existingIdx >= 0) {
                current[existingIdx] = current[existingIdx].copy(endDate = null)
            } else {
                // Close any earlier open period cleanly before starting a new one.
                for (i in current.indices) {
                    val r = current[i]
                    if (r.endDate == null && r.startDate.isBefore(startDate)) {
                        val defaultEnd = r.startDate.plusDays((CyclePredictor.DEFAULT_PERIOD_LENGTH - 1).toLong())
                        val closedEnd = if (defaultEnd.isBefore(startDate)) defaultEnd else startDate.minusDays(1)
                        current[i] = r.copy(endDate = if (closedEnd.isBefore(r.startDate)) r.startDate else closedEnd)
                    }
                }
                current.add(PeriodRecord(id = nextId++, startDate = startDate, endDate = null))
            }

            prefs[Keys.PERIOD_RECORDS_JSON] = encodeRecords(current.sortedBy { it.startDate })
            prefs[Keys.NEXT_RECORD_ID] = nextId
            prefs[Keys.LAST_CONFIRMED_DATE] = today.toString()
        }
    }

    suspend fun logPeriodEnd(endDate: LocalDate, today: LocalDate) {
        context.perioDataStore.edit { prefs ->
            val current = decodeRecords(prefs[Keys.PERIOD_RECORDS_JSON]).sortedBy { it.startDate }.toMutableList()
            if (current.isEmpty()) return@edit

            val targetIndex = current.indexOfLast { !it.startDate.isAfter(endDate) }
            if (targetIndex < 0) return@edit

            val target = current[targetIndex]
            val clampedEnd = if (endDate.isBefore(target.startDate)) target.startDate else endDate
            // If user taps "Log period end" while on an open period on today, end it yesterday
            // if they want it over right now, OR set endDate = clampedEnd.
            // Setting endDate = clampedEnd marks the exact final day of the period.
            current[targetIndex] = target.copy(endDate = clampedEnd)

            prefs[Keys.PERIOD_RECORDS_JSON] = encodeRecords(current.sortedBy { it.startDate })
            prefs[Keys.LAST_CONFIRMED_DATE] = today.toString()
        }
    }

    /**
     * Ends an active period immediately (used by Home's "Log period end" toggle row so the status
     * flips off active right away if started before today, or closes today cleanly).
     */
    suspend fun endActivePeriod(today: LocalDate) {
        context.perioDataStore.edit { prefs ->
            val current = decodeRecords(prefs[Keys.PERIOD_RECORDS_JSON]).sortedBy { it.startDate }.toMutableList()
            val idx = current.indexOfLast { !it.startDate.isAfter(today) }
            if (idx < 0) return@edit
            val latest = current[idx]
            if (latest.startDate == today && latest.endDate == null) {
                // Started today and user toggled it back off: undo today's accidental start
                current.removeAt(idx)
            } else {
                val endDay = if (today.isAfter(latest.startDate)) today.minusDays(1) else today
                current[idx] = latest.copy(endDate = endDay)
            }
            prefs[Keys.PERIOD_RECORDS_JSON] = encodeRecords(current.sortedBy { it.startDate })
            prefs[Keys.LAST_CONFIRMED_DATE] = today.toString()
        }
    }

    suspend fun toggleDay(date: LocalDate, today: LocalDate, averagePeriodLength: Int) {
        context.perioDataStore.edit { prefs ->
            val current = decodeRecords(prefs[Keys.PERIOD_RECORDS_JSON])
            var nextId = prefs[Keys.NEXT_RECORD_ID] ?: (current.maxOfOrNull { it.id }?.plus(1L) ?: 1L)
            val updated = CyclePredictor.togglePeriodDay(
                records = current,
                date = date,
                today = today,
                averagePeriodLength = averagePeriodLength,
                nextIdProvider = { nextId++ },
            )
            prefs[Keys.PERIOD_RECORDS_JSON] = encodeRecords(updated)
            prefs[Keys.NEXT_RECORD_ID] = nextId
        }
    }

    suspend fun upsertRecord(record: PeriodRecord) {
        context.perioDataStore.edit { prefs ->
            val current = decodeRecords(prefs[Keys.PERIOD_RECORDS_JSON]).toMutableList()
            var nextId = prefs[Keys.NEXT_RECORD_ID] ?: (current.maxOfOrNull { it.id }?.plus(1L) ?: 1L)
            val idx = current.indexOfFirst { it.id == record.id }
            if (idx >= 0) {
                current[idx] = record
            } else {
                val assignedId = if (record.id > 0L) record.id else nextId++
                current.add(record.copy(id = assignedId))
            }
            prefs[Keys.PERIOD_RECORDS_JSON] = encodeRecords(current.sortedBy { it.startDate })
            prefs[Keys.NEXT_RECORD_ID] = nextId
        }
    }

    suspend fun deleteRecord(id: Long) {
        context.perioDataStore.edit { prefs ->
            val current = decodeRecords(prefs[Keys.PERIOD_RECORDS_JSON]).filterNot { it.id == id }
            prefs[Keys.PERIOD_RECORDS_JSON] = encodeRecords(current)
        }
    }

    suspend fun setUserName(name: String) {
        context.perioDataStore.edit { prefs ->
            prefs[Keys.USER_NAME] = name.trim()
        }
    }

    suspend fun setManualCycleLength(days: Int?) {
        context.perioDataStore.edit { prefs ->
            if (days == null) {
                prefs.remove(Keys.MANUAL_CYCLE_LENGTH)
            } else {
                prefs[Keys.MANUAL_CYCLE_LENGTH] = days.coerceIn(
                    CyclePredictor.MIN_CYCLE_LENGTH,
                    CyclePredictor.MAX_CYCLE_LENGTH,
                )
            }
        }
    }

    suspend fun setPeriodPromptEnabled(enabled: Boolean) {
        context.perioDataStore.edit { prefs ->
            prefs[Keys.PERIOD_PROMPT_ENABLED] = enabled
        }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.perioDataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = mode.storageKey
        }
    }

    suspend fun recordPromptShown(today: LocalDate) {
        context.perioDataStore.edit { prefs ->
            prefs[Keys.LAST_PROMPT_DATE] = today.toString()
        }
    }

    suspend fun recordUpdateChecked(epochDay: Long) {
        context.perioDataStore.edit { prefs ->
            prefs[Keys.LAST_UPDATE_CHECK_DAY] = epochDay
        }
    }

    suspend fun exportDataJson(): String {
        val state = stateFlow.first()
        val root = JSONObject().apply {
            put("app", "Perio")
            put("exportedAt", LocalDate.now().toString())
            put("userName", state.userName)
            put("manualCycleLength", state.manualCycleLength ?: JSONObject.NULL)
            val arr = JSONArray()
            state.records.sortedBy { it.startDate }.forEach { record ->
                arr.put(
                    JSONObject().apply {
                        put("startDate", record.startDate.toString())
                        put("endDate", record.endDate?.toString() ?: JSONObject.NULL)
                    },
                )
            }
            put("periods", arr)
        }
        return root.toString(2)
    }

    suspend fun deleteAllData() {
        context.perioDataStore.edit { it.clear() }
    }

    private fun encodeRecords(records: List<PeriodRecord>): String {
        val arr = JSONArray()
        for (record in records) {
            arr.put(
                JSONObject().apply {
                    put("id", record.id)
                    put("start", record.startDate.toString())
                    if (record.endDate != null) {
                        put("end", record.endDate.toString())
                    }
                },
            )
        }
        return arr.toString()
    }

    private fun decodeRecords(json: String?): List<PeriodRecord> {
        if (json.isNullOrBlank()) return emptyList()
        return try {
            val arr = JSONArray(json)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val id = obj.optLong("id", (i + 1).toLong())
                    val start = parseIsoDateOrNull(obj.optString("start")) ?: continue
                    val endRaw = obj.optString("end", "")
                    val end = if (endRaw.isNotBlank()) parseIsoDateOrNull(endRaw) else null
                    add(PeriodRecord(id = id, startDate = start, endDate = end))
                }
            }.sortedBy { it.startDate }
        } catch (_: Throwable) {
            emptyList()
        }
    }

    private fun parseIsoDateOrNull(value: String): LocalDate? = try {
        LocalDate.parse(value)
    } catch (_: Throwable) {
        null
    }
}
